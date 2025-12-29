import React, { useState, useEffect, useMemo } from 'react';
import { Container, Row, Col, Form, Button, Card, Tab, Tabs, Table, Badge, Modal } from 'react-bootstrap';
import userService from '../services/userService';
import deviceService from '../services/deviceService';
import ChatComponent from '../components/ChatComponent';

const AdminPage = () => {
    const [activeTab, setActiveTab] = useState('users');
    
    // User management state
    const [users, setUsers] = useState([]);
    const [newUsername, setNewUsername] = useState('');
    const [newUserAge, setNewUserAge] = useState('');
    const [newUserAddress, setNewUserAddress] = useState('');
    
    // Device management state
    const [devices, setDevices] = useState([]);
    const [deviceName, setDeviceName] = useState('');
    const [deviceDescription, setDeviceDescription] = useState('');
    const [maxConsumption, setMaxConsumption] = useState('');
    
    // Device assignment state
    const [selectedUserId, setSelectedUserId] = useState('');
    const [selectedDeviceId, setSelectedDeviceId] = useState('');
    
    // Modal state
    const [showUserModal, setShowUserModal] = useState(false);
    const [editingUser, setEditingUser] = useState(null);
    const [showDeviceModal, setShowDeviceModal] = useState(false);
    const [editingDevice, setEditingDevice] = useState(null);

    const sortedUsers = useMemo(() => 
        [...users].sort((a, b) => a.name.localeCompare(b.name)), 
        [users]
    );

    const sortedDevices = useMemo(() => 
        [...devices].sort((a, b) => a.name.localeCompare(b.name)), 
        [devices]
    );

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
                age: Number(newUserAge),
                address: newUserAddress
            });
            setNewUsername('');
            setNewUserAge('');
            setNewUserAddress('');
            fetchUsers();
        } catch (error) {
            alert('Failed to create user: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleUpdateUser = async () => {
        if (!editingUser) return;
        try {
            await userService.update(editingUser.id, {
                name: editingUser.name,
                age: Number(editingUser.age),
                address: editingUser.address
            });
            setShowUserModal(false);
            setEditingUser(null);
            fetchUsers();
        } catch (error) {
            alert('Failed to update user: ' + (error.response?.data?.message || error.message));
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

    const openUserModal = (user) => {
        setEditingUser(user ? { ...user } : { name: '', age: '', address: '' });
        setShowUserModal(true);
    };

    const handleCreateDevice = async (e) => {
        e.preventDefault();
        try {
            await deviceService.create({ 
                name: deviceName,
                description: deviceDescription,
                maxConsumption: Number(maxConsumption)
            });
            setDeviceName('');
            setDeviceDescription('');
            setMaxConsumption('');
            fetchDevices();
        } catch (error) {
            alert('Failed to create device: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleUpdateDevice = async () => {
        if (!editingDevice) return;
        if (!editingDevice.name || !editingDevice.description || editingDevice.description.trim() === '' || editingDevice.maxConsumption === '' || editingDevice.maxConsumption == null) {
            alert('Please fill in Name, Description, and Max Consumption before saving.');
            return;
        }
        try {
            await deviceService.update(editingDevice.id, {
                name: editingDevice.name,
                description: editingDevice.description,
                maxConsumption: Number(editingDevice.maxConsumption)
            });
            setShowDeviceModal(false);
            setEditingDevice(null);
            fetchDevices();
        } catch (error) {
            alert('Failed to update device: ' + (error.response?.data?.message || error.message));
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

    const openDeviceModal = async (device) => {
        // Open modal with whatever we have, then load full details (includes description)
        setShowDeviceModal(true);
        if (device) {
            setEditingDevice({ ...device, description: device.description || '' });
            try {
                const res = await deviceService.getById(device.id);
                // Ensure all required fields are present for PUT validation
                const full = res.data || {};
                setEditingDevice({
                    id: full.id || device.id,
                    name: full.name ?? device.name ?? '',
                    description: full.description ?? '',
                    maxConsumption: full.maxConsumption ?? device.maxConsumption ?? ''
                });
            } catch (err) {
                console.error('Failed to load device details:', err);
            }
        } else {
            setEditingDevice({ name: '', description: '', maxConsumption: '' });
        }
    };

    const deviceLookup = useMemo(() => {
        const map = new Map();
        devices.forEach((device) => {
            map.set(device.id, device);
        });
        return map;
    }, [devices]);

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
            fetchUsers();
            fetchDevices();
        } catch (error) {
            alert('Failed to assign device: ' + (error.response?.data?.message || error.message));
        }
    };

    const handleUnassignDevice = async (userId, deviceId) => {
        if (!userId || !deviceId) {
            return;
        }
        try {
            await deviceService.unassignDeviceFromUser(userId, deviceId);
            fetchUsers();
            fetchDevices();
        } catch (error) {
            alert('Failed to unassign device: ' + (error.response?.data?.message || error.message));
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
                                            <Form.Label className="fw-semibold">Age</Form.Label>
                                            <Form.Control 
                                                type="number"
                                                min={18}
                                                placeholder="Enter age (18+)" 
                                                value={newUserAge} 
                                                onChange={(e) => setNewUserAge(e.target.value)} 
                                                required 
                                            />
                                        </Form.Group>
                                        <Form.Group className="mb-3">
                                            <Form.Label className="fw-semibold">Address</Form.Label>
                                            <Form.Control 
                                                type="text" 
                                                placeholder="Enter address" 
                                                value={newUserAddress} 
                                                onChange={(e) => setNewUserAddress(e.target.value)} 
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
                                                <th>#</th>
                                                <th>Name</th>
                                                <th>Age</th>
                                                <th>Address</th>
                                                <th>Actions</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {sortedUsers.map((user, index) => (
                                                <tr key={user.id}>
                                                    <td>{index + 1}</td>
                                                    <td className="fw-semibold">{user.name}</td>
                                                    <td>{user.age}</td>
                                                    <td>{user.address}</td>
                                                    <td>
                                                        <Button 
                                                            variant="outline-primary" 
                                                            size="sm" 
                                                            className="me-2"
                                                            onClick={() => openUserModal(user)}
                                                        >
                                                            Edit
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
                                            <Form.Label className="fw-semibold">Description</Form.Label>
                                            <Form.Control 
                                                type="text" 
                                                placeholder="Short description" 
                                                value={deviceDescription} 
                                                onChange={(e) => setDeviceDescription(e.target.value)} 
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
                                                <th>#</th>
                                                <th>Device Name</th>
                                                <th>Max Consumption</th>
                                                <th>Actions</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {sortedDevices.map((device, index) => (
                                                <tr key={device.id}>
                                                    <td>{index + 1}</td>
                                                    <td className="fw-semibold">{device.name}</td>
                                                    <td>
                                                        <Badge bg="warning" text="dark">
                                                            {device.maxConsumption}W
                                                        </Badge>
                                                    </td>
                                                    <td>
                                                        <Button 
                                                            variant="outline-primary" 
                                                            size="sm" 
                                                            className="me-2"
                                                            onClick={() => openDeviceModal(device)}
                                                        >
                                                            Edit
                                                        </Button>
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
                        <Col lg={6} className="mb-4">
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
                                                {sortedUsers.map(user => (
                                                    <option key={user.id} value={user.id}>
                                                        {user.name}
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
                                                {sortedDevices.map(device => (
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

                    <Row className="mt-4">
                        <Col>
                            <Card className="shadow-sm border-0">
                                <Card.Header className="bg-light">
                                    <h5 className="mb-0">Current Assignments</h5>
                                </Card.Header>
                                <Card.Body>
                                    {sortedUsers.map((user, index) => (
                                        <div key={user.id} className="mb-4">
                                            <h6 className="fw-bold">{index + 1}. {user.name}</h6>
                                            {user.deviceIds && user.deviceIds.length > 0 ? (
                                                <ul className="list-group">
                                                    {user.deviceIds.map(deviceId => {
                                                        const device = deviceLookup.get(deviceId);
                                                        if (!device) return null;
                                                        return (
                                                            <li key={deviceId} className="list-group-item d-flex justify-content-between align-items-center">
                                                                <div>
                                                                    {device.name}
                                                                    <Badge bg="warning" text="dark" className="ms-2">
                                                                        {device.maxConsumption}W
                                                                    </Badge>
                                                                </div>
                                                                <Button
                                                                    variant="outline-danger"
                                                                    size="sm"
                                                                    onClick={() => handleUnassignDevice(user.id, deviceId)}
                                                                >
                                                                    Unassign
                                                                </Button>
                                                            </li>
                                                        );
                                                    })}
                                                </ul>
                                            ) : (
                                                <p className="text-muted">No devices assigned to this user.</p>
                                            )}
                                        </div>
                                    ))}
                                    {users.length === 0 && (
                                        <p className="text-muted text-center">No users found.</p>
                                    )}
                                </Card.Body>
                            </Card>
                        </Col>
                    </Row>
                </Tab>
            </Tabs>

            {/* User Edit Modal */}
            <Modal show={showUserModal} onHide={() => setShowUserModal(false)} centered>
                <Modal.Header closeButton>
                    <Modal.Title>Edit User</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {editingUser && (
                        <Form>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Name</Form.Label>
                                <Form.Control 
                                    type="text" 
                                    value={editingUser.name} 
                                    onChange={(e) => setEditingUser({...editingUser, name: e.target.value})} 
                                />
                            </Form.Group>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Age</Form.Label>
                                <Form.Control 
                                    type="number"
                                    min={18}
                                    value={editingUser.age} 
                                    onChange={(e) => setEditingUser({...editingUser, age: e.target.value})} 
                                />
                            </Form.Group>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Address</Form.Label>
                                <Form.Control 
                                    type="text" 
                                    value={editingUser.address} 
                                    onChange={(e) => setEditingUser({...editingUser, address: e.target.value})} 
                                />
                            </Form.Group>
                        </Form>
                    )}
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="secondary" onClick={() => setShowUserModal(false)}>
                        Cancel
                    </Button>
                    <Button variant="primary" onClick={handleUpdateUser}>
                        Save Changes
                    </Button>
                </Modal.Footer>
            </Modal>

            {/* Device Edit Modal */}
            <Modal show={showDeviceModal} onHide={() => setShowDeviceModal(false)} centered>
                <Modal.Header closeButton>
                    <Modal.Title>Edit Device</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {editingDevice && (
                        <Form>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Device Name</Form.Label>
                                <Form.Control 
                                    type="text" 
                                    value={editingDevice.name} 
                                    onChange={(e) => setEditingDevice({...editingDevice, name: e.target.value})} 
                                />
                            </Form.Group>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Description</Form.Label>
                                <Form.Control 
                                    type="text" 
                                    value={editingDevice.description || ''} 
                                    onChange={(e) => setEditingDevice({...editingDevice, description: e.target.value})} 
                                />
                            </Form.Group>
                            <Form.Group className="mb-3">
                                <Form.Label className="fw-semibold">Max Consumption (W)</Form.Label>
                                <Form.Control 
                                    type="number" 
                                    value={editingDevice.maxConsumption} 
                                    onChange={(e) => setEditingDevice({...editingDevice, maxConsumption: e.target.value})} 
                                />
                            </Form.Group>
                        </Form>
                    )}
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="secondary" onClick={() => setShowDeviceModal(false)}>
                        Cancel
                    </Button>
                    <Button variant="primary" onClick={handleUpdateDevice}>
                        Save Changes
                    </Button>
                </Modal.Footer>
            </Modal>
        </Container>

        {/* Floating Admin Chat Widget */}
        <ChatComponent />
    );
};

export default AdminPage;
