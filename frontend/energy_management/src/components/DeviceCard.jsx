import React from 'react';
import { Card, Button } from 'react-bootstrap';

const DeviceCard = ({ device, onClick }) => {
    return (
        <Card style={{ width: '18rem', margin: '10px', cursor: 'pointer' }} onClick={() => onClick(device)}>
            <Card.Body>
                <Card.Title>{device.name || "Device"}</Card.Title>
                <Card.Subtitle className="mb-2 text-muted">ID: {device.id}</Card.Subtitle>
                <Card.Text>
                    <strong>Description:</strong> {device.description}
                    <br />
                    <strong>Address:</strong> {device.address}
                    <br />
                    <strong>Max Consumption:</strong> {device.maxHourlyConsumption} kWh
                </Card.Text>
                <Button variant="primary">View Real-time Data</Button>
            </Card.Body>
        </Card>
    );
};

export default DeviceCard;
