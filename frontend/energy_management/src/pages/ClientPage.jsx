import React, { useState, useEffect } from 'react';
import { Container, Row, Col, Card, Badge, Alert, Spinner } from 'react-bootstrap';
import authService from '../services/auth';
import deviceService from '../services/deviceService';

const ClientPage = () => {
    const [devices, setDevices] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [username, setUsername] = useState('');

    useEffect(() => {
        // Get username immediately
        const currentUser = authService.getCurrentUser();
        if (currentUser) {
            setUsername(currentUser.username || 'User');
        }
        
        const fetchDevices = async () => {
            try {
                console.log('Current User:', currentUser); // Debug log
                
                if (currentUser && currentUser.id) {
                    const response = await deviceService.getDevicesForUser(currentUser.id);
                    setDevices(response.data);
                } else {
                    setError('Could not identify user. Please log in again.');
                }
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
                    {devices.map((device) => (
                        <Col key={device.id} md={6} lg={4} className="mb-4">
                            <Card className="shadow-sm border-0 h-100" style={{ borderRadius: '1rem' }}>
                                <Card.Body className="p-4">
                                    <div className="d-flex justify-content-between align-items-start mb-3">
                                        <h5 className="fw-bold mb-0">{device.name}</h5>
                                        <Badge bg="success" pill>Active</Badge>
                                    </div>
                                    <div className="mb-3">
                                        <p className="text-muted small mb-1">Device ID</p>
                                        <p className="fw-semibold mb-0">#{device.id}</p>
                                    </div>
                                    <div className="mb-3">
                                        <p className="text-muted small mb-1">Description</p>
                                        <p className="mb-0">{device.description || 'No description available'}</p>
                                    </div>
                                    <div className="mb-3">
                                        <p className="text-muted small mb-1">Address</p>
                                        <p className="mb-0">{device.address || 'Not specified'}</p>
                                    </div>
                                    <div className="p-3 bg-light rounded">
                                        <p className="text-muted small mb-1">Max Energy Consumption</p>
                                        <h4 className="text-primary mb-0">
                                            {device.maxEnergyConsumption || device.maxConsumption || 'N/A'} 
                                            <span className="fs-6 text-muted"> kWh</span>
                                        </h4>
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