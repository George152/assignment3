import React, { useState, useEffect } from 'react';
import { Container, Row, Col, Form, Button, Card, Tab, Tabs, Table, Badge, Modal } from 'react-bootstrap';
import userService from '../services/userService';
import deviceService from '../services/deviceService';

const AdminPage = () => {
    const [activeTab, setActiveTab] = useState('users');
    
    // User management state
    const [users, setUsers] = useState([]);
    const [newUsername, setNewUsername] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [selectedUserRole, setSelectedUserRole] = useState('');
    const [userIdForRoleChange, setUserIdForRoleChange] = useState('');
    
    // Device management state
    const [devices, setDevices] = useState([]);
    const [deviceName, setDeviceName] = useState('');
    const [maxConsumption, setMaxConsumption] = useState('');
    
    // Device assignment state
    const [selectedUserId, setSelectedUserId] = useState('');
    const [selectedDeviceId, setSelectedDeviceId] = useState('');
    
    // Modal state
    const [showRoleModal, setShowRoleModal] = useState(false);
    const [roleChangeUser, setRoleChangeUser] = useState(null);

    useEffect(() => {
        fetchUsers();
        fetchDevices();
    }, []);

    const fetchUsers = async () => {
        try {
            console.log('Calling userService.getAll()...');
            const response = await userService.getAll();
            console.log('Fetched users response:', response);
            console.log('Fetched users data:', response.data);
            setUsers(response.data);
        } catch (error) {
            console.error('Error fetching users:', error);
            console.error('Error config:', error.config);
            console.error('Error response:', error.response);
        }
    };

    const fetchDevices = async () => {
        try {
            console.log('Calling deviceService.getAll()...');
            const response = await deviceService.getAll();
            console.log('Fetched devices response:', response);
            console.log('Fetched devices data:', response.data);
            setDevices(response.data);
        } catch (error) {
            console.error('Error fetching devices:', error);
            console.error('Error config:', error.config);
            console.error('Error response:', error.response);
        }
    };

    const handleCreateUser = async (e) => {
        e.preventDefault();
        try {
            await userService.create({ 
                name: newUsername,
                address: 'Default Address',
                age: 25
            });
            setNewUsername('');
            setNewPassword('');
            fetchUsers();
        } catch (error) {
            alert('Failed to create user: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleDeleteUser = async (id) => {
        if (window.confirm('Are you sure you want to delete this user?')) {
            try {
                await userService.remove(id);
                fetchUsers();
            } catch (error) {
                alert('Failed to delete user: ' + (error.response?.data?.message || error.message));
            }
        }
    };

    const openRoleModal = (user) => {
        setRoleChangeUser(user);
        setUserIdForRoleChange(user.id);
        setSelectedUserRole(user.role);
        setShowRoleModal(true);
    };

    const handleChangeRole = async () => {
        try {
            await userService.changeRole(userIdForRoleChange, selectedUserRole);
            setShowRoleModal(false);
            fetchUsers();
        } catch (error) {
            alert('Failed to change user role: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleCreateDevice = async (e) => {
        e.preventDefault();
        try {
            await deviceService.create({ 
                name: deviceName, 
                maxConsumption: Number(maxConsumption),
                description: 'New Device',
                address: 'Default Address'
            });
            setDeviceName('');
            setMaxConsumption('');
            fetchDevices();
        } catch (error) {
            alert('Failed to create device: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleDeleteDevice = async (id) => {
        if (window.confirm('Are you sure you want to delete this device?')) {
            try {
                await deviceService.remove(id);
                fetchDevices();
            } catch (error) {
                alert('Failed to delete device: ' + (error.response?.data?.message || error.message));
            }
        }
    };

    const handleAssignDevice = async (e) => {
        e.preventDefault();
        if (!selectedUserId || !selectedDeviceId) {
            alert('Please select both user and device');
            return;
        }
        try {
            await deviceService.assignDeviceToUser(selectedUserId, selectedDeviceId);
            alert('Device assigned successfully!');
            setSelectedUserId('');
            setSelectedDeviceId('');
        } catch (error) {
            alert('Failed to assign device: ' + (error.response?.data?.message || error.message));
        }
    };

    return (
        <Container className="py-5">
            <div className="mb-4">
                <h1 className="fw-bold text-primary">Admin Dashboard</h1>
                <p className="text-muted">Manage users, devices, and assignments</p>
            </div>

            <Tabs
                activeKey={activeTab}
                onSelect={(k) => setActiveTab(k)}
                className="mb-4"
            >
                {/* USERS TAB */}
                <Tab eventKey="users" title="👥 Users">
                    <Row>
                        <Col lg={4} className="mb-4">
                            <Card className="shadow-sm border-0 h-100">
                                <Card.Header className="bg-primary text-white">
                                    <h5 className="mb-0">Create New User</h5>
                                </Card.Header>
                                <Card.Body>
                                    <Form onSubmit={handleCreateUser}>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Username</Form.Label>
                                            <Form.Control 
                                                type="text" 
                                                placeholder="Enter username" 
                                                value={newUsername} 
                                                onChange={(e) => setNewUsername(e.target.value)} 
                                                required 
                                            />
                                        </Form.Group>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Password</Form.Label>
                                            <Form.Control 
                                                type="password" 
                                                placeholder="Enter password" 
                                                value={newPassword} 
                                                onChange={(e) => setNewPassword(e.target.value)} 
                                                required 
                                            />
                                        </Form.Group>
                                        <Button variant="primary" type="submit" className="w-100">
                                            Create User
                                        </Button>
                                    </Form>
                                </Card.Body>
                            </Card>
                        </Col>
                        <Col lg={8}>
                            <Card className="shadow-sm border-0">
                                <Card.Header className="bg-light">
                                    <h5 className="mb-0">All Users ({users.length})</h5>
                                </Card.Header>
                                <Card.Body className="p-0">
                                    <Table responsive hover className="mb-0">
                                        <thead className="table-light">
                                            <tr>
                                                <th>ID</th>
                                                <th>Username</th>
                                                <th>Role</th>
                                                <th>Actions</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {users.map(user => (
                                                <tr key={user.id}>
                                                    <td>{user.id}</td>
                                                    <td className="fw-semibold">{user.username}</td>
                                                    <td>
                                                        <Badge bg={user.role === 'ADMIN' ? 'danger' : 'success'}>
                                                            {user.role}
                                                        </Badge>
                                                    </td>
                                                    <td>
                                                        <Button 
                                                            variant="outline-primary" 
                                                            size="sm" 
                                                            className="me-2"
                                                            onClick={() => openRoleModal(user)}
                                                        >
                                                            Change Role
                                                        </Button>
                                                        <Button 
                                                            variant="outline-danger" 
                                                            size="sm" 
                                                            onClick={() => handleDeleteUser(user.id)}
                                                        >
                                                            Delete
                                                        </Button>
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </Table>
                                </Card.Body>
                            </Card>
                        </Col>
                    </Row>
                </Tab>

                {/* DEVICES TAB */}
                <Tab eventKey="devices" title="⚡ Devices">
                    <Row>
                        <Col lg={4} className="mb-4">
                            <Card className="shadow-sm border-0 h-100">
                                <Card.Header className="bg-success text-white">
                                    <h5 className="mb-0">Create New Device</h5>
                                </Card.Header>
                                <Card.Body>
                                    <Form onSubmit={handleCreateDevice}>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Device Name</Form.Label>
                                            <Form.Control 
                                                type="text" 
                                                placeholder="e.g., Air Conditioner" 
                                                value={deviceName} 
                                                onChange={(e) => setDeviceName(e.target.value)} 
                                                required 
                                            />
                                        </Form.Group>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Max Consumption (W)</Form.Label>
                                            <Form.Control 
                                                type="number" 
                                                placeholder="e.g., 1500" 
                                                value={maxConsumption} 
                                                onChange={(e) => setMaxConsumption(e.target.value)} 
                                                required 
                                            />
                                        </Form.Group>
                                        <Button variant="success" type="submit" className="w-100">
                                            Create Device
                                        </Button>
                                    </Form>
                                </Card.Body>
                            </Card>
                        </Col>
                        <Col lg={8}>
                            <Card className="shadow-sm border-0">
                                <Card.Header className="bg-light">
                                    <h5 className="mb-0">All Devices ({devices.length})</h5>
                                </Card.Header>
                                <Card.Body className="p-0">
                                    <Table responsive hover className="mb-0">
                                        <thead className="table-light">
                                            <tr>
                                                <th>ID</th>
                                                <th>Device Name</th>
                                                <th>Max Consumption</th>
                                                <th>Actions</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {devices.map(device => (
                                                <tr key={device.id}>
                                                    <td>{device.id}</td>
                                                    <td className="fw-semibold">{device.name}</td>
                                                    <td>
                                                        <Badge bg="warning" text="dark">
                                                            {device.maxConsumption}W
                                                        </Badge>
                                                    </td>
                                                    <td>
                                                        <Button 
                                                            variant="outline-danger" 
                                                            size="sm" 
                                                            onClick={() => handleDeleteDevice(device.id)}
                                                        >
                                                            Delete
                                                        </Button>
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </Table>
                                </Card.Body>
                            </Card>
                        </Col>
                    </Row>
                </Tab>

                {/* ASSIGN DEVICES TAB */}
                <Tab eventKey="assign" title="🔗 Assign Devices">
                    <Row className="justify-content-center">
                        <Col lg={6}>
                            <Card className="shadow-sm border-0">
                                <Card.Header className="bg-info text-white">
                                    <h5 className="mb-0">Assign Device to User</h5>
                                </Card.Header>
                                <Card.Body>
                                    <Form onSubmit={handleAssignDevice}>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Select User</Form.Label>
                                            <Form.Select 
                                                size="lg"
                                                value={selectedUserId}
                                                onChange={(e) => setSelectedUserId(e.target.value)}
                                            >
                                                <option value="">Choose a user...</option>
                                                {users.map(user => (
                                                    <option key={user.id} value={user.id}>
                                                        {user.username} ({user.role})
                                                    </option>
                                                ))}
                                            </Form.Select>
                                        </Form.Group>
                                        <Form.Group className="mb-4">
                                            <Form.Label className="fw-semibold">Select Device</Form.Label>
                                            <Form.Select 
                                                size="lg"
                                                value={selectedDeviceId}
                                                onChange={(e) => setSelectedDeviceId(e.target.value)}
                                            >
                                                <option value="">Choose a device...</option>
                                                {devices.map(device => (
                                                    <option key={device.id} value={device.id}>
                                                        {device.name} ({device.maxConsumption}W)
                                                    </option>
                                                ))}
                                            </Form.Select>
                                        </Form.Group>
                                        <Button variant="info" type="submit" className="w-100" size="lg">
                                            Assign Device
                                        </Button>
                                    </Form>
                                </Card.Body>
                            </Card>
                        </Col>
                    </Row>
                </Tab>
            </Tabs>

            {/* Role Change Modal */}
            <Modal show={showRoleModal} onHide={() => setShowRoleModal(false)} centered>
                <Modal.Header closeButton>
                    <Modal.Title>Change User Role</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {roleChangeUser && (
                        <>
                            <p>Change role for user: <strong>{roleChangeUser.username}</strong></p>
                            <Form.Group>
                                <Form.Label className="fw-semibold">Select New Role</Form.Label>
                                <Form.Select 
                                    value={selectedUserRole}
                                    onChange={(e) => setSelectedUserRole(e.target.value)}
                                    size="lg"
                                >
                                    <option value="CLIENT">CLIENT</option>
                                    <option value="ADMIN">ADMIN</option>
                                </Form.Select>
                            </Form.Group>
                        </>
                    )}
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="secondary" onClick={() => setShowRoleModal(false)}>
                        Cancel
                    </Button>
                    <Button variant="primary" onClick={handleChangeRole}>
                        Update Role
                    </Button>
                </Modal.Footer>
            </Modal>
        </Container>
    );
};

export default AdminPage;
