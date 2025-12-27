import React, { useState, useEffect, useRef } from 'react';
import { Card, Form, InputGroup, Button, Container, ListGroup, Badge, Row, Col } from 'react-bootstrap';
import { useAuth } from '../context/AuthContext';

const AdminChatPage = () => {
    const [messages, setMessages] = useState({});
    const [activeChatUser, setActiveChatUser] = useState(null);
    const [inputValue, setInputValue] = useState('');
    const [isConnected, setIsConnected] = useState(false);
    const [unreadCounts, setUnreadCounts] = useState({});

    const wsRef = useRef(null);
    const messagesEndRef = useRef(null);
    const { user } = useAuth();

    // Only allow Admin access (Protected Route handles this too, but good to check)
    if (user?.role !== 'ADMIN') return <div>Access Denied</div>;

    useEffect(() => {
        const clientId = "admin";
        const wsUrl = `ws://localhost:8085/ws/${clientId}`;
        const ws = new WebSocket(wsUrl);
        wsRef.current = ws;

        ws.onopen = () => {
            console.log('Admin Chat Dashboard Connected');
            setIsConnected(true);
        };

        ws.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                handleIncomingMessage(data);
            } catch (e) {
                console.error("Ws Error", e);
            }
        };

        ws.onclose = () => setIsConnected(false);

        return () => ws.close();
    }, [user]);

    const handleIncomingMessage = (data) => {
        // data: { sender_id, recipient_id, content, timestamp, type? }
        const senderId = data.sender_id;

        // Ignore own echoes if any
        if (senderId === 'admin') return;

        let conversationId = senderId;

        // If system forwarded it or it's a response we are overhearing
        if (senderId === 'system' && data.recipient_id) {
            // This logic depends on what exactly the backend broadcasts.
            // Currently backend broadcasts "chat.admin" messages to admin.
            // And "chat.response" messages to admin.
            return; // Simplified for now, focus on user messages
        }

        // Standard user message
        setMessages(prev => {
            const hist = prev[conversationId] || [];
            return { ...prev, [conversationId]: [...hist, { ...data, sender: 'them' }] };
        });

        if (activeChatUser !== conversationId) {
            setUnreadCounts(prev => ({ ...prev, [conversationId]: (prev[conversationId] || 0) + 1 }));
        }
    };

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [messages, activeChatUser]);

    const handleSendMessage = (e) => {
        e.preventDefault();
        if (!inputValue.trim() || !wsRef.current || !activeChatUser) return;

        const payload = JSON.stringify({
            recipient_id: activeChatUser,
            content: inputValue,
            type: 'admin' // Reply logic
        });
        wsRef.current.send(payload);

        setMessages(prev => {
            const hist = prev[activeChatUser] || [];
            return { ...prev, [activeChatUser]: [...hist, { content: inputValue, sender: 'me', timestamp: new Date().toISOString() }] };
        });
        setInputValue('');
    };

    return (
        <Container fluid className="py-4" style={{ height: '90vh' }}>
            <Row className="h-100">
                {/* Sidebar */}
                <Col md={3} className="h-100 border-end">
                    <Card className="h-100 shadow-sm">
                        <Card.Header className="bg-dark text-white">
                            <h5 className="mb-0">Support Requests</h5>
                        </Card.Header>
                        <ListGroup variant="flush" style={{ overflowY: 'auto' }}>
                            {Object.keys(messages).length === 0 && <div className="p-3 text-muted text-center">No active chats</div>}
                            {Object.keys(messages).map(userId => (
                                <ListGroup.Item
                                    key={userId}
                                    action
                                    active={activeChatUser === userId}
                                    onClick={() => { setActiveChatUser(userId); setUnreadCounts(p => ({ ...p, [userId]: 0 })); }}
                                    className="d-flex justify-content-between align-items-center"
                                >
                                    <div className="text-truncate" title={userId}>
                                        User: {userId.substring(0, 8)}...
                                    </div>
                                    {unreadCounts[userId] > 0 && <Badge bg="danger" pill>{unreadCounts[userId]}</Badge>}
                                </ListGroup.Item>
                            ))}
                        </ListGroup>
                    </Card>
                </Col>

                {/* Chat Area */}
                <Col md={9} className="h-100">
                    <Card className="h-100 shadow-lg">
                        <Card.Header className="bg-white border-bottom">
                            <h5 className="mb-0">
                                {activeChatUser ? `Chat with User: ${activeChatUser}` : 'Select a conversation'}
                            </h5>
                        </Card.Header>
                        <Card.Body className="d-flex flex-column p-0 bg-light">
                            {activeChatUser ? (
                                <>
                                    <div className="flex-grow-1 p-4" style={{ overflowY: 'auto' }}>
                                        {(messages[activeChatUser] || []).map((msg, idx) => (
                                            <div key={idx} className={`d-flex mb-3 ${msg.sender === 'me' ? 'justify-content-end' : 'justify-content-start'}`}>
                                                <div
                                                    className={`p-3 rounded shadow-sm ${msg.sender === 'me' ? 'bg-primary text-white' : 'bg-white border'}`}
                                                    style={{ maxWidth: '70%' }}
                                                >
                                                    {msg.content}
                                                    <div className="small opacity-75 mt-1" style={{ fontSize: '0.7em' }}>
                                                        {msg.timestamp ? new Date(msg.timestamp).toLocaleTimeString() : ''}
                                                    </div>
                                                </div>
                                            </div>
                                        ))}
                                        <div ref={messagesEndRef} />
                                    </div>
                                    <div className="p-3 bg-white border-top">
                                        <Form onSubmit={handleSendMessage}>
                                            <InputGroup>
                                                <Form.Control
                                                    placeholder="Type a reply..."
                                                    value={inputValue}
                                                    onChange={(e) => setInputValue(e.target.value)}
                                                    disabled={!isConnected}
                                                />
                                                <Button type="submit" variant="primary" disabled={!isConnected}>Send Reply</Button>
                                            </InputGroup>
                                        </Form>
                                    </div>
                                </>
                            ) : (
                                <div className="h-100 d-flex align-items-center justify-content-center text-muted">
                                    <div className="text-center">
                                        <h3>👋</h3>
                                        <p>Select a user from the sidebar to start chatting.</p>
                                    </div>
                                </div>
                            )}
                        </Card.Body>
                    </Card>
                </Col>
            </Row>
        </Container>
    );
};

export default AdminChatPage;
