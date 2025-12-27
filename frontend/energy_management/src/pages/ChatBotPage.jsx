import React, { useState, useEffect, useRef } from 'react';
import { Card, Form, InputGroup, Button, Container } from 'react-bootstrap';
import { useAuth } from '../context/AuthContext';

const ChatBotPage = () => {
    const [messages, setMessages] = useState([]);
    const [inputValue, setInputValue] = useState('');
    const [isConnected, setIsConnected] = useState(false);
    const wsRef = useRef(null);
    const messagesEndRef = useRef(null);
    const { user } = useAuth();

    useEffect(() => {
        if (!user) return;
        const clientId = user.id;
        const wsUrl = `ws://localhost:8085/ws/${clientId}`;
        const ws = new WebSocket(wsUrl);
        wsRef.current = ws;

        ws.onopen = () => {
            console.log('Bot Chat Connected');
            setIsConnected(true);
        };

        ws.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                // Only process bot/system messages here
                // We might receive Admin messages too if broadcast, but let's filter roughly
                if (data.sender_id === 'system_bot' || data.sender_id === 'system') {
                    setMessages(prev => [...prev, { text: data.content, sender: 'bot' }]);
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
            type: 'bot' // IMPORTANT: Route to Bot
        });
        wsRef.current.send(payload);

        setMessages(prev => [...prev, { text: inputValue, sender: 'me' }]);
        setInputValue('');
    };

    return (
        <Container className="py-4">
            <Card className="shadow-lg" style={{ height: '70vh' }}>
                <Card.Header className="bg-success text-white">
                    <h4>🤖 AI Assistant</h4>
                </Card.Header>
                <Card.Body style={{ overflowY: 'auto' }}>
                    <div className="d-flex flex-column gap-2">
                        <div className="align-self-start bg-light p-3 rounded shadow-sm" style={{ maxWidth: '75%' }}>
                            Hello! I am your automated assistant. Ask me about prices, hours, or how to use the app.
                        </div>
                        {messages.map((msg, idx) => (
                            <div
                                key={idx}
                                className={`p-3 rounded shadow-sm text-white ${msg.sender === 'me' ? 'align-self-end bg-primary' : 'align-self-start bg-dark'}`}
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
                                placeholder="Ask me something..."
                                value={inputValue}
                                onChange={(e) => setInputValue(e.target.value)}
                                disabled={!isConnected}
                            />
                            <Button type="submit" variant="success" disabled={!isConnected}>Send</Button>
                        </InputGroup>
                    </Form>
                </Card.Footer>
            </Card>
        </Container>
    );
};

export default ChatBotPage;
