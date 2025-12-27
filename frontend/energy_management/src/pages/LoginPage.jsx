import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { Container, Row, Col, Form, Button, Alert, Card } from 'react-bootstrap';
import authService from '../services/auth';
import { useAuth } from '../context/AuthContext';

const LoginPage = () => {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const navigate = useNavigate();
    const location = useLocation();
    const { login } = useAuth(); // Use Hook

    useEffect(() => {
        if (location.state?.error) {
            setError(location.state.error);
        }
    }, [location.state]);

    const handleLogin = async (e) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            const data = await login(username, password);
            // Get user from context or data - assuming login returns token, we need user
            // But context updates asynchronously. 
            // Ideally we check the user from the return or just navigate.
            // We can check the role from the token directly here for navigation or wait for context.
            // Simpler: decode token again or let context handle it. 
            // Let's rely on the result of login service.

            const user = authService.getCurrentUser(); // Still valid to use for immediate nav check

            console.log('User logged in:', user);

            if (user && user.role === 'ADMIN') {
                navigate('/admin');
            } else if (user && user.role === 'CLIENT') {
                navigate('/client');
            } else {
                navigate('/client');
            }
        } catch (err) {
            setError('Invalid username or password. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div style={{ backgroundColor: '#f0f2f5', minHeight: '100vh' }} className="d-flex align-items-center">
            <Container>
                <Row className="justify-content-center">
                    <Col md={6} lg={5} xl={4}>
                        <Card className="shadow-lg border-0" style={{ borderRadius: '1rem' }}>
                            <Card.Body className="p-5">
                                <div className="text-center mb-4">
                                    <h2 className="fw-bold mb-2" style={{ color: '#1c2a48' }}>Welcome Back</h2>
                                    <p className="text-muted">Login to manage your energy.</p>
                                </div>

                                <Form onSubmit={handleLogin}>
                                    <Form.Group className="mb-3">
                                        <Form.Label className="fw-semibold">Username</Form.Label>
                                        <Form.Control
                                            type="text"
                                            placeholder="Enter your username"
                                            value={username}
                                            onChange={(e) => setUsername(e.target.value)}
                                            required
                                            size="lg"
                                            disabled={loading}
                                            style={{ borderRadius: '0.5rem' }}
                                        />
                                    </Form.Group>

                                    <Form.Group className="mb-4">
                                        <Form.Label className="fw-semibold">Password</Form.Label>
                                        <Form.Control
                                            type="password"
                                            placeholder="Enter your password"
                                            value={password}
                                            onChange={(e) => setPassword(e.target.value)}
                                            required
                                            size="lg"
                                            disabled={loading}
                                            style={{ borderRadius: '0.5rem' }}
                                        />
                                    </Form.Group>

                                    {error && <Alert variant="danger" className="mb-3">{error}</Alert>}

                                    <Button
                                        variant="primary"
                                        type="submit"
                                        className="w-100 py-2 fw-semibold"
                                        size="lg"
                                        disabled={loading}
                                        style={{ borderRadius: '0.5rem', backgroundColor: '#0d6efd', borderColor: '#0d6efd' }}
                                    >
                                        {loading ? 'Signing In...' : 'Sign In'}
                                    </Button>
                                </Form>

                                <hr className="my-4" />

                                <div className="text-center">
                                    <p className="text-muted mb-0">
                                        Don't have an account? <Link to="/register" className="fw-semibold text-decoration-none">Register here</Link>
                                    </p>
                                </div>
                            </Card.Body>
                        </Card>
                    </Col>
                </Row>
            </Container>
        </div>
    );
};

export default LoginPage;
