const express = require('express');
const app = express();
const PORT = process.env.PORT || 8081;

app.use(express.json());

// Log incoming upstream request
app.use((req, res, next) => {
    console.log(`[Upstream Backend] Received ${req.method} ${req.url} from Client IP: ${req.headers['x-forwarded-for'] || req.ip}`);
    next();
});

app.get('/api/v1/orders', (req, res) => {
    res.json({
        service: "Order Microservice",
        status: "200 OK",
        orderId: `ORD-${Math.floor(100000 + Math.random() * 900000)}`,
        timestamp: new Date().toISOString()
    });
});

app.post('/api/v1/login', (req, res) => {
    res.json({
        service: "Auth Microservice",
        status: "200 OK",
        token: "jwt_token_sample_abc123xyz",
        timestamp: new Date().toISOString()
    });
});

app.get('/api/v1/products', (req, res) => {
    res.json({
        service: "Catalog Microservice",
        status: "200 OK",
        items: ["Laptop", "Smartphone", "Headphones"],
        timestamp: new Date().toISOString()
    });
});

app.get('/hello', (req, res) => {
    res.json({
        service: "Core Gateway Target",
        status: "200 OK",
        message: "Hello from Upstream Docker Container!"
    });
});

app.listen(PORT, () => {
    console.log(`🚀 Upstream Microservice listening on port ${PORT}`);
});
