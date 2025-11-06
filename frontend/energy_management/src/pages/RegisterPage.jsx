import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Container, Row, Col, Form, Button, Alert, Card } from 'react-bootstrap';
import authService from '../services/auth';

const RegisterPage = () => {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');
    const [loading, setLoading] = useState(false);
    const navigate = useNavigate();

    const handleRegister = async (e) => {
        e.preventDefault();
        setError('');
        setSuccess('');

        if (password !== confirmPassword) {
            setError('Passwords do not match');
            return;
        }

        if (password.length < 6) {
            setError('Password must be at least 6 characters long');
            return;
        }

        setLoading(true);

        try {
            await authService.register(username, password);
            setSuccess('Registration successful! Redirecting to login...');
            setTimeout(() => {
                navigate('/login');
            }, 2000);
        } catch (err) {
            setError('Registration failed. Username might already be taken.');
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
                                    <h2 className="fw-bold mb-2" style={{ color: '#1c2a48' }}>Create Your Account</h2>
                                    <p className="text-muted">Join the Energy Management platform.</p>
                                </div>

                                <Form onSubmit={handleRegister}>
                                    <Form.Group className="mb-3">
                                        <Form.Label className="fw-semibold">Username</Form.Label>
                                        <Form.Control 
                                            type="text" 
                                            placeholder="Choose a username" 
                                            value={username} 
                                            onChange={(e) => setUsername(e.target.value)} 
                                            required 
                                            size="lg"
                                            disabled={loading}
                                            style={{ borderRadius: '0.5rem' }}
                                        />
                                    </Form.Group>

                                    <Form.Group className="mb-3">
                                        <Form.Label className="fw-semibold">Password</Form.Label>
                                        <Form.Control 
                                            type="password" 
                                            placeholder="Create a password" 
                                            value={password} 
                                            onChange={(e) => setPassword(e.target.value)} 
                                            required 
                                            size="lg"
                                            disabled={loading}
                                            style={{ borderRadius: '0.5rem' }}
                                        />
                                        <Form.Text className="text-muted">
                                            Must be at least 6 characters long.
                                        </Form.Text>
                                    </Form.Group>

                                    <Form.Group className="mb-4">
                                        <Form.Label className="fw-semibold">Confirm Password</Form.Label>
                                        <Form.Control 
                                            type="password" 
                                            placeholder="Confirm your password" 
                                            value={confirmPassword} 
                                            onChange={(e) => setConfirmPassword(e.target.value)} 
                                            required 
                                            size="lg"
                                            disabled={loading}
                                            style={{ borderRadius: '0.5rem' }}
                                        />
                                    </Form.Group>

                                    {error && <Alert variant="danger" className="mb-3">{error}</Alert>}
                                    {success && <Alert variant="success" className="mb-3">{success}</Alert>}

                                    <Button 
                                        variant="primary" 
                                        type="submit" 
                                        className="w-100 py-2 fw-semibold" 
                                        size="lg"
                                        disabled={loading}
                                        style={{ borderRadius: '0.5rem', backgroundColor: '#0d6efd', borderColor: '#0d6efd' }}
                                    >
                                        {loading ? 'Creating Account...' : 'Create Account'}
                                    </Button>
                                </Form>

                                <hr className="my-4" />

                                <div className="text-center">
                                    <p className="text-muted mb-0">
                                        Already have an account? <Link to="/login" className="fw-semibold text-decoration-none">Login here</Link>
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

export default RegisterPage;
