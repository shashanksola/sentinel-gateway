import { Component, OnInit, OnDestroy, ChangeDetectorRef, ElementRef, ViewChild, AfterViewInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Chart, registerables } from 'chart.js';

Chart.register(...registerables);

interface RateLimitEvent {
  id: string;
  timestamp: number;
  clientKey: string;
  algorithm: string;
  allowed: boolean;
  remainingTokens: number;
  capacity: number;
  retryAfterSeconds: number;
  resetTimestamp: number;
  endpoint: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="app-layout">
      <!-- Top Navbar -->
      <header class="navbar">
        <div class="brand">
          <div class="logo">⚡</div>
          <div class="brand-title">
            <h1>SentinelGateway</h1>
            <span class="sub">Grafana Real-Time Traffic & Rate Limit Dashboard</span>
          </div>
        </div>
        <div class="sse-badge" [class.connected]="isConnected">
          <span class="dot"></span>
          <span>{{ isConnected ? 'SSE Stream Live' : 'Disconnected' }}</span>
        </div>
      </header>

      <main class="dashboard-body">
        <!-- Algorithm Switcher Panel -->
        <div class="card">
          <div class="card-header">
            <h3>⚙️ Dynamic Strategy Switcher</h3>
            <span class="active-badge">Active: {{ activeAlgorithm }}</span>
          </div>
          <div class="algo-pills">
            <button 
              *ngFor="let algo of algorithms" 
              class="pill-btn" 
              [class.active]="algo === activeAlgorithm"
              (click)="switchAlgorithm(algo)">
              {{ formatAlgoName(algo) }}
            </button>
          </div>
        </div>

        <!-- Metrics Row -->
        <div class="metrics-grid">
          <div class="metric-card">
            <span class="label">Total Evaluated Traffic</span>
            <span class="value main-val">{{ totalRequests }}</span>
          </div>
          <div class="metric-card">
            <span class="label">Allowed Traffic (200 OK)</span>
            <span class="value success-val">{{ allowedRequests }}</span>
          </div>
          <div class="metric-card">
            <span class="label">Throttled Requests (429)</span>
            <span class="value danger-val">{{ blockedRequests }}</span>
          </div>
          <div class="metric-card">
            <span class="label">Block Rate Percentage</span>
            <span class="value warning-val">{{ blockRate }}%</span>
          </div>
        </div>

        <!-- Real-Time Moving Grafana Chart -->
        <div class="card">
          <div class="card-header">
            <h3>📊 Live Moving Traffic Volume (Requests / Sec)</h3>
            <span class="rate-tag">Hierarchical Rate Limiting (Per-Client + Global)</span>
          </div>
          <div class="chart-wrapper">
            <canvas #trafficChart></canvas>
          </div>
        </div>

        <!-- Telemetry Log Feed -->
        <div class="card">
          <div class="card-header">
            <h3>📡 Real-Time Telemetry Event Log</h3>
            <span class="count-tag">{{ events.length }} events</span>
          </div>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Time</th>
                  <th>Status</th>
                  <th>Algorithm</th>
                  <th>Client IP / Key</th>
                  <th>Remaining Quota</th>
                  <th>Reset (UTC)</th>
                  <th>Endpoint Route</th>
                </tr>
              </thead>
              <tbody>
                <tr *ngFor="let ev of events">
                  <td class="muted">{{ formatTime(ev.timestamp) }}</td>
                  <td>
                    <span class="badge" [class.allowed]="ev.allowed" [class.blocked]="!ev.allowed">
                      {{ ev.allowed ? '200 ALLOWED' : '429 BLOCKED' }}
                    </span>
                  </td>
                  <td><span class="code">{{ ev.algorithm }}</span></td>
                  <td>
                    <span class="code" [class.global-key]="ev.clientKey === 'GLOBAL'">{{ ev.clientKey }}</span>
                  </td>
                  <td><strong>{{ ev.remainingTokens }}</strong> / {{ ev.capacity }}</td>
                  <td class="muted">{{ formatReset(ev.resetTimestamp) }}</td>
                  <td><span class="code">{{ ev.endpoint }}</span></td>
                </tr>
                <tr *ngIf="events.length === 0">
                  <td colspan="7" class="empty-msg">
                    Waiting for k6 load test traffic stream...
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    .app-layout { display: flex; flex-direction: column; min-height: 100vh; background: #0b0f19; color: #f9fafb; }
    .navbar { background: rgba(17, 24, 39, 0.85); backdrop-filter: blur(12px); border-bottom: 1px solid #1f293d; padding: 1rem 2rem; display: flex; align-items: center; justify-content: space-between; position: sticky; top: 0; z-index: 100; }
    .brand { display: flex; align-items: center; gap: 0.75rem; }
    .logo { width: 34px; height: 34px; background: linear-gradient(135deg, #6366f1, #8b5cf6); border-radius: 8px; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 1.1rem; color: white; }
    .brand-title h1 { font-size: 1.2rem; font-weight: 700; }
    .sub { font-size: 0.75rem; color: #9ca3af; }
    .sse-badge { display: flex; align-items: center; gap: 0.5rem; font-size: 0.85rem; background: rgba(239, 68, 68, 0.1); color: #ef4444; border: 1px solid rgba(239, 68, 68, 0.2); padding: 0.35rem 0.85rem; border-radius: 9999px; }
    .sse-badge.connected { background: rgba(16, 185, 129, 0.1); color: #10b981; border-color: rgba(16, 185, 129, 0.2); }
    .dot { width: 8px; height: 8px; background: currentColor; border-radius: 50%; }
    .dashboard-body { padding: 2rem; max-width: 1400px; margin: 0 auto; width: 100%; display: flex; flex-direction: column; gap: 1.5rem; }
    .card { background: #111827; border: 1px solid #1f293d; border-radius: 12px; padding: 1.5rem; }
    .card-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.25rem; }
    .card-header h3 { font-size: 1rem; font-weight: 600; }
    .active-badge { font-size: 0.85rem; color: #6366f1; font-weight: 600; }
    .rate-tag { font-size: 0.8rem; color: #9ca3af; background: rgba(31, 41, 55, 0.6); padding: 0.2rem 0.6rem; border-radius: 6px; }
    .algo-pills { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0.75rem; }
    .pill-btn { background: rgba(31, 41, 55, 0.5); border: 1px solid #1f293d; color: #9ca3af; padding: 0.75rem 1rem; border-radius: 8px; font-size: 0.85rem; font-weight: 500; cursor: pointer; transition: all 0.2s; }
    .pill-btn:hover { background: #1f2937; color: white; }
    .pill-btn.active { background: #6366f1; color: white; border-color: #6366f1; font-weight: 600; box-shadow: 0 0 12px rgba(99, 102, 241, 0.3); }
    .metrics-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1.25rem; }
    .metric-card { background: #111827; border: 1px solid #1f293d; border-radius: 12px; padding: 1.25rem; display: flex; flex-direction: column; gap: 0.4rem; }
    .label { font-size: 0.75rem; font-weight: 600; color: #9ca3af; text-transform: uppercase; }
    .value { font-size: 1.8rem; font-weight: 700; }
    .main-val { color: #f9fafb; }
    .success-val { color: #10b981; }
    .danger-val { color: #ef4444; }
    .warning-val { color: #f59e0b; }
    .chart-wrapper { height: 260px; position: relative; width: 100%; }
    .table-wrapper { overflow-x: auto; max-height: 420px; overflow-y: auto; }
    table { width: 100%; border-collapse: collapse; text-align: left; font-size: 0.85rem; }
    th { background: rgba(31, 41, 55, 0.7); color: #9ca3af; padding: 0.75rem 1rem; font-weight: 600; position: sticky; top: 0; }
    td { padding: 0.75rem 1rem; border-bottom: 1px solid #1f293d; }
    .badge { display: inline-flex; padding: 0.2rem 0.5rem; border-radius: 9999px; font-size: 0.75rem; font-weight: 600; }
    .badge.allowed { background: rgba(16, 185, 129, 0.15); color: #10b981; border: 1px solid rgba(16, 185, 129, 0.3); }
    .badge.blocked { background: rgba(239, 68, 68, 0.15); color: #ef4444; border: 1px solid rgba(239, 68, 68, 0.3); }
    .code { font-family: monospace; background: rgba(31, 41, 55, 0.8); padding: 0.15rem 0.35rem; border-radius: 4px; color: #d1d5db; font-size: 0.8rem; }
    .code.global-key { background: rgba(245, 158, 11, 0.2); color: #f59e0b; border: 1px solid rgba(245, 158, 11, 0.3); }
    .muted { color: #9ca3af; }
    .empty-msg { text-align: center; color: #9ca3af; padding: 2rem; }
    .count-tag { font-size: 0.8rem; color: #9ca3af; background: rgba(31, 41, 55, 0.6); padding: 0.2rem 0.5rem; border-radius: 4px; }
  `]
})
export class AppComponent implements OnInit, OnDestroy, AfterViewInit {
  @ViewChild('trafficChart') trafficChartRef!: ElementRef<HTMLCanvasElement>;
  private chart!: Chart;

  activeAlgorithm = 'TOKEN_BUCKET';
  algorithms = ['TOKEN_BUCKET', 'LEAKY_BUCKET', 'FIXED_WINDOW_COUNTING', 'SLIDING_WINDOW_LOG', 'SLIDING_WINDOW_COUNTING'];
  
  totalRequests = 0;
  allowedRequests = 0;
  blockedRequests = 0;
  blockRate = '0.0';
  
  isConnected = false;
  events: RateLimitEvent[] = [];
  private eventSource: EventSource | null = null;
  private timer: any;

  // Real-time chart data buffers per second
  private currentAllowedSec = 0;
  private currentBlockedSec = 0;

  constructor(private http: HttpClient, private cdr: ChangeDetectorRef) {}

  ngOnInit() {
    this.fetchActiveAlgorithm();
    this.initSSE();
  }

  ngAfterViewInit() {
    this.initChart();
    this.startChartInterval();
  }

  ngOnDestroy() {
    if (this.eventSource) this.eventSource.close();
    if (this.timer) clearInterval(this.timer);
    if (this.chart) this.chart.destroy();
  }

  initChart() {
    const ctx = this.trafficChartRef.nativeElement.getContext('2d');
    if (!ctx) return;

    const initialLabels = Array.from({ length: 30 }, (_, i) => `${30 - i}s ago`).reverse();
    const zeroData = Array(30).fill(0);

    this.chart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: initialLabels,
        datasets: [
          {
            label: 'Allowed Requests (200 OK / sec)',
            data: [...zeroData],
            borderColor: '#10b981',
            backgroundColor: 'rgba(16, 185, 129, 0.15)',
            borderWidth: 2.5,
            fill: true,
            tension: 0.4,
            pointRadius: 0
          },
          {
            label: 'Blocked Requests (429 / sec)',
            data: [...zeroData],
            borderColor: '#ef4444',
            backgroundColor: 'rgba(239, 68, 68, 0.15)',
            borderWidth: 2.5,
            fill: true,
            tension: 0.4,
            pointRadius: 0
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        scales: {
          x: {
            grid: { color: '#1f293d' },
            ticks: { color: '#9ca3af', maxTicksLimit: 10 }
          },
          y: {
            beginAtZero: true,
            grid: { color: '#1f293d' },
            ticks: { color: '#9ca3af', precision: 0 }
          }
        },
        plugins: {
          legend: {
            labels: { color: '#f9fafb', font: { family: 'Inter', size: 12 } }
          }
        }
      }
    });
  }

  startChartInterval() {
    this.timer = setInterval(() => {
      if (!this.chart) return;

      const timeLabel = new Date().toLocaleTimeString();
      const labels = this.chart.data.labels as string[];
      labels.push(timeLabel);
      labels.shift();

      this.chart.data.datasets[0].data.push(this.currentAllowedSec);
      this.chart.data.datasets[0].data.shift();

      this.chart.data.datasets[1].data.push(this.currentBlockedSec);
      this.chart.data.datasets[1].data.shift();

      this.chart.update('none');

      // Reset per-second buffers
      this.currentAllowedSec = 0;
      this.currentBlockedSec = 0;
    }, 1000);
  }

  fetchActiveAlgorithm() {
    this.http.get<any>('http://localhost:8080/api/v1/rate-limiter/algorithm').subscribe({
      next: (res: any) => {
        this.activeAlgorithm = res.activeAlgorithm;
        this.cdr.detectChanges();
      },
      error: (err: any) => console.error('Failed to fetch algorithm', err)
    });
  }

  switchAlgorithm(algo: string) {
    this.http.post<any>(`http://localhost:8080/api/v1/rate-limiter/algorithm/${algo}`, {}).subscribe({
      next: (res: any) => {
        this.activeAlgorithm = res.activeAlgorithm;
        this.cdr.detectChanges();
      },
      error: (err: any) => alert('Failed to switch algorithm')
    });
  }

  initSSE() {
    this.eventSource = new EventSource('http://localhost:8080/api/v1/rate-limiter/stream');

    this.eventSource.onopen = () => {
      this.isConnected = true;
      this.cdr.detectChanges();
    };

    this.eventSource.addEventListener('connected', () => {
      this.isConnected = true;
      this.cdr.detectChanges();
    });

    this.eventSource.addEventListener('rate-limit-event', (e: MessageEvent) => {
      const event: RateLimitEvent = JSON.parse(e.data);
      this.events.unshift(event);
      if (this.events.length > 50) this.events.pop();

      this.totalRequests++;
      if (event.allowed) {
        this.allowedRequests++;
        this.currentAllowedSec++;
      } else {
        this.blockedRequests++;
        this.currentBlockedSec++;
      }

      this.blockRate = ((this.blockedRequests / this.totalRequests) * 100).toFixed(1);
      this.cdr.detectChanges();
    });

    this.eventSource.onerror = () => {
      this.isConnected = false;
      this.cdr.detectChanges();
    };
  }

  formatAlgoName(name: string): string {
    return name.replace(/_/g, ' ');
  }

  formatTime(ts: number): string {
    return new Date(ts).toLocaleTimeString();
  }

  formatReset(ts: number): string {
    return ts ? new Date(ts * 1000).toLocaleTimeString() : 'N/A';
  }
}
