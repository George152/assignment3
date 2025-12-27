import React, { useState, useEffect, useRef } from 'react';
import { Card, Form, InputGroup, Button, Container } from 'react-bootstrap';
import { useAuth } from '../context/AuthContext';

const ChatAdminPage = () => {
    const [messages, setMessages] = useState([]);
    const [inputValue, setInputValue] = useState('');
    const [isConnected, setIsConnected] = useState(false);
    const wsRef = useRef(null);
    const messagesEndRef = useRef(null);
    const { user } = useAuth();

    // For admins, this page acts as the Dashboard
    // But for Client, this is "Contact Support"

    useEffect(() => {
        if (!user) return;
        const clientId = user.id; // Or 'admin' if role is admin? 
        // If User is Client -> Connect as User
        // If User is Admin -> Connect as 'admin'? 
        // The NavBar/App should handle access. 
        // If I am Client visiting this page, I want to talk TO admin.

        const wsUrl = `ws://localhost:8085/ws/${clientId}`;
        const ws = new WebSocket(wsUrl);
        wsRef.current = ws;

        ws.onopen = () => {
            console.log('Admin Chat Connected');
            setIsConnected(true);
        };

        ws.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                // Filter: we want messages from 'admin' (replies)
                if (data.sender_id === 'admin') {
                    setMessages(prev => [...prev, { text: data.content, sender: 'admin' }]);
                }
            } catch (e) {
                console.error(e);
            }
        };

        ws.onclose = () => setIsConnected(false);

        return () => ws.close();
    }, [user]);

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [messages]);

    const handleSendMessage = (e) => {
        e.preventDefault();
        if (!inputValue.trim() || !wsRef.current) return;

        const payload = JSON.stringify({
            content: inputValue,
            type: 'admin' // IMPORTANT: Route to Admin
        });
        wsRef.current.send(payload);

        setMessages(prev => [...prev, { text: inputValue, sender: 'me' }]);
        setInputValue('');
    };

    return (
        <Container className="py-4">
            <Card className="shadow-lg" style={{ height: '70vh' }}>
                <Card.Header className="bg-warning text-dark">
                    <h4>👨‍💼 Contact Administrator</h4>
                </Card.Header>
                <Card.Body style={{ overflowY: 'auto' }}>
                    <div className="d-flex flex-column gap-2">
                        <div className="align-self-start bg-light p-3 rounded shadow-sm" style={{ maxWidth: '75%' }}>
                            Welcome to Live Support. An administrator will be with you shortly.
                        </div>
                        {messages.map((msg, idx) => (
                            <div
                                key={idx}
                                className={`p-3 rounded shadow-sm ${msg.sender === 'me' ? 'align-self-end bg-primary text-white' : 'align-self-start bg-warning text-dark'}`}
                                style={{ maxWidth: '75%' }}
                            >
                                {msg.text}
                            </div>
                        ))}
                        <div ref={messagesEndRef} />
                    </div>
                </Card.Body>
                <Card.Footer>
                    <Form onSubmit={handleSendMessage}>
                        <InputGroup>
                            <Form.Control
                                placeholder="Describe your issue..."
                                value={inputValue}
                                onChange={(e) => setInputValue(e.target.value)}
                                disabled={!isConnected}
                            />
                            <Button type="submit" variant="warning" disabled={!isConnected}>Send</Button>
                        </InputGroup>
                    </Form>
                </Card.Footer>
            </Card>
        </Container>
    );
};

export default ChatAdminPage;
