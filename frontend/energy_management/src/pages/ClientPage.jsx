import React, { useState, useEffect } from 'react';
import { Container, Row, Col, Card, Badge, Alert, Spinner } from 'react-bootstrap';
import authService from '../services/auth';
import deviceService from '../services/deviceService';
import userService from '../services/userService';

const ClientPage = () => {
    const [devices, setDevices] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [username, setUsername] = useState('');

    useEffect(() => {
        const fetchDevices = async () => {
            const currentUser = authService.getCurrentUser();
            if (currentUser) {
                setUsername(currentUser.username || 'User');
            }

            try {
                if (!currentUser) {
                    setError('Could not identify user. Please log in again.');
                    return;
                }

                const normalizedName = (currentUser.username || '').trim().toLowerCase();
                const usersResponse = await userService.getAll();
                const matchingUsers = (usersResponse.data || []).filter((person) =>
                    (person.name || '').trim().toLowerCase() === normalizedName
                );

                if (matchingUsers.length === 0) {
                    setError('Could not identify user profile. Please log in again.');
                    return;
                }

                const matchedUser = matchingUsers.find((p) => (p.deviceIds || []).length > 0) || matchingUsers[0];

                if (!matchedUser) {
                    setError('Could not identify user profile. Please log in again.');
                    return;
                }

                const response = await deviceService.getDevicesForUser(matchedUser.id);
                setDevices(response.data);
            } catch (err) {
                setError('Failed to load devices. The server might be down or you have no assigned devices.');
                console.error('Error fetching devices:', err);
            } finally {
                setLoading(false);
            }
        };

        fetchDevices();
    }, []);

    if (loading) {
        return (
            <Container className="d-flex justify-content-center align-items-center" style={{ height: 'calc(100vh - 56px)' }}>
                <Spinner animation="border" variant="primary" />
                <span className="ms-3">Loading devices...</span>
            </Container>
        );
    }

    return (
        <Container className="py-5">
            <div className="mb-4">
                <h1 className="fw-bold text-primary">Welcome, {username}!</h1>
                <p className="text-muted">Here are your assigned energy devices</p>
            </div>

            {error && <Alert variant="warning">{error}</Alert>}

            {!error && devices.length === 0 ? (
                <Alert variant="info" className="text-center py-5">
                    <h4>No devices assigned yet</h4>
                    <p className="mb-0">Please contact your administrator to assign devices to your account.</p>
                </Alert>
            ) : (
                <Row>
                    {devices.map((device, index) => (
                        <Col key={device.id} md={6} lg={4} className="mb-4">
                            <Card className="h-100 shadow-sm border-0" style={{ borderRadius: '18px', overflow: 'hidden' }}>
                                <div className="px-4 pt-3 d-flex justify-content-between align-items-center" style={{ background: '#f7f9fc' }}>
                                    <span className="text-muted small">Device #{index + 1}</span>
                                    <Badge bg="success" pill className="px-3 py-2">Active</Badge>
                                </div>
                                <Card.Body className="p-4">
                                    <div className="text-center mb-3">
                                        <h5 className="fw-bold mb-1">{device.name}</h5>
                                        <p className="text-muted small mb-0">{device.address || 'Address not set'}</p>
                                    </div>
                                    <div className="mb-3">
                                        <p className="text-muted small mb-1">Description</p>
                                        <p className="mb-0">{device.description || 'No description available'}</p>
                                    </div>
                                    <div className="p-3 rounded mb-3" style={{ background: '#eef2fa' }}>
                                        <p className="text-muted small mb-1">Max Energy Consumption</p>
                                        <div className="d-flex align-items-baseline gap-2">
                                            <h4 className="mb-0 text-primary">
                                                {device.maxEnergyConsumption || device.maxConsumption || 'N/A'}
                                            </h4>
                                            <span className="text-muted">kWh</span>
                                        </div>
                                    </div>
                                    <div className="d-grid">
                                        <a href={`/client/history/${device.id}`} className="btn btn-outline-primary">
                                            View History
                                        </a>
                                    </div>
                                </Card.Body>
                            </Card>
                        </Col>
                    ))}
                </Row>
            )}
        </Container>
    );
};

export default ClientPage;
