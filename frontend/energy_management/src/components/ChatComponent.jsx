import React, { useState, useEffect, useRef } from 'react';
import { Button, Card, Form, InputGroup, ListGroup, Badge, Row, Col } from 'react-bootstrap';
import { useAuth } from '../context/AuthContext';

const ChatComponent = () => {
    const [isOpen, setIsOpen] = useState(false);

    // Messages structure: { userId: [ {text, sender, timestamp}, ... ] }
    // sender: 'me' (admin/user sent), 'them' (user/admin/system sent)
    const [messages, setMessages] = useState({});

    const [activeChatUser, setActiveChatUser] = useState(null);
    const [inputValue, setInputValue] = useState('');
    const [isConnected, setIsConnected] = useState(false);
    const [unreadCounts, setUnreadCounts] = useState({});

    const wsRef = useRef(null);
    const messagesEndRef = useRef(null);
    const { user } = useAuth();

    const isAdmin = user?.role === 'ADMIN';

    // Connection Logic
    useEffect(() => {
        if (!user) {
            if (wsRef.current) wsRef.current.close();
            setIsConnected(false);
            return;
        }

        // Avoid double connect
        if (wsRef.current && wsRef.current.readyState === 1) return;

        const clientId = isAdmin ? "admin" : user.id;
        console.log("Connecting to Chat WS as:", clientId);

        const wsUrl = `ws://localhost:8085/ws/${clientId}`;
        const ws = new WebSocket(wsUrl);
        wsRef.current = ws;

        ws.onopen = () => {
            console.log('Chat connected');
            setIsConnected(true);
        };

        ws.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                handleIncomingMessage(data);
            } catch (e) {
                console.error("Chat JSON Error", e);
            }
        };

        ws.onclose = () => {
            console.log('Chat disconnected');
            setIsConnected(false);
            wsRef.current = null;
        };

        ws.onerror = (err) => {
            console.error("Chat WS Error", err);
        };

        return () => {
            if (ws.readyState === 1) ws.close();
        };
    }, [user, isAdmin]);

    const handleIncomingMessage = (data) => {
        // data: { sender_id, recipient_id, content, timestamp }
        const senderId = data.sender_id;

        // If I am Admin
        if (isAdmin) {
            // If sender is 'admin', it's my own message echoed back (or broadcast). Ignore or dedupe.
            if (senderId === 'admin') return;

            // Message from a User (or System on behalf of user?)
            // Chat Service sends 'chat.response' -> sender_id='system'. 
            // BUT we want to know WHICH user context it is.
            // If System is replying to User A, Admin sees that? 
            // If WebsocketService broadcasts 'chat.response' with recipient_id=UserA, Admin sees it.

            let conversationId = senderId;

            // If system sent it, check recipient to know which chat it belongs to
            if (senderId === 'system' && data.recipient_id) {
                conversationId = data.recipient_id; // It's a reply to this user
            }

            setMessages(prev => {
                const hist = prev[conversationId] || [];
                return { ...prev, [conversationId]: [...hist, { ...data, sender: 'them' }] };
            });

            if (activeChatUser !== conversationId) {
                setUnreadCounts(prev => ({ ...prev, [conversationId]: (prev[conversationId] || 0) + 1 }));
            }
        }
        // If I am Client
        else {
            // Only care if meant for me (Websocket service filters, but just in case)
            setMessages(prev => {
                const hist = prev['support'] || [];
                return { ...prev, 'support': [...hist, { ...data, sender: 'them' }] };
            });
        }
    };

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, [messages, activeChatUser, isOpen]);

    const handleSendMessage = (e) => {
        e.preventDefault();
        if (!inputValue.trim() || !wsRef.current) return;

        if (isAdmin) {
            if (!activeChatUser) return;
            const payload = JSON.stringify({
                recipient_id: activeChatUser,
                content: inputValue
            });
            wsRef.current.send(payload);

            // Add to UI
            setMessages(prev => {
                const hist = prev[activeChatUser] || [];
                return { ...prev, [activeChatUser]: [...hist, { content: inputValue, sender: 'me', timestamp: new Date().toISOString() }] };
            });
        } else {
            wsRef.current.send(inputValue);
            setMessages(prev => {
                const hist = prev['support'] || [];
                return { ...prev, 'support': [...hist, { content: inputValue, sender: 'me', timestamp: new Date().toISOString() }] };
            });
        }
        setInputValue('');
    };

    if (!user) return null;

    // --- ADMIN UI ---
    if (isAdmin) {
        if (!isOpen) {
            return (
                <Button
                    variant="dark"
                    className="rounded-circle p-3 shadow-lg position-fixed"
                    style={{ bottom: '20px', right: '20px', width: '60px', height: '60px', zIndex: 1000 }}
                    onClick={() => setIsOpen(true)}
                >
                    Admin
                </Button>
            );
        }

        return (
            <Card className="position-fixed shadow-lg" style={{ bottom: '20px', right: '20px', width: '600px', height: '500px', zIndex: 1000 }}>
                <Card.Header className="bg-dark text-white d-flex justify-content-between align-items-center">
                    <span>Admin Support Panel</span>
                    <Button variant="link" className="text-white p-0" onClick={() => setIsOpen(false)}>X</Button>
                </Card.Header>
                <Card.Body className="p-0 d-flex">
                    {/* Sidebar: Users */}
                    <div className="border-end" style={{ width: '200px', overflowY: 'auto' }}>
                        <div className="p-2 fw-bold text-muted small bg-light">Active Conversations</div>
                        <ListGroup variant="flush">
                            {Object.keys(messages).map(userId => (
                                <ListGroup.Item
                                    key={userId}
                                    action
                                    active={activeChatUser === userId}
                                    onClick={() => { setActiveChatUser(userId); setUnreadCounts(p => ({ ...p, [userId]: 0 })); }}
                                    className="d-flex justify-content-between align-items-center"
                                >
                                    <div className="text-truncate" title={userId}>{userId.substring(0, 8)}...</div>
                                    {unreadCounts[userId] > 0 && <Badge bg="danger" pill>{unreadCounts[userId]}</Badge>}
                                </ListGroup.Item>
                            ))}
                            {Object.keys(messages).length === 0 && <div className="p-3 text-muted small text-center">No messages yet</div>}
                        </ListGroup>
                    </div>

                    {/* Main: Chat Area */}
                    <div className="d-flex flex-column flex-grow-1">
                        {activeChatUser ? (
                            <>
                                <div className="p-2 border-bottom fw-bold bg-light">Chat with: {activeChatUser}</div>
                                <div className="flex-grow-1 p-3" style={{ overflowY: 'auto' }}>
                                    {(messages[activeChatUser] || []).map((msg, i) => (
                                        <div key={i} className={`d-flex mb-2 ${msg.sender === 'me' ? 'justify-content-end' : 'justify-content-start'}`}>
                                            <div className={`p-2 rounded ${msg.sender === 'me' ? 'bg-primary text-white' : 'bg-secondary text-white'}`} style={{ maxWidth: '80%' }}>
                                                {msg.content || msg.text}
                                            </div>
                                        </div>
                                    ))}
                                    <div ref={messagesEndRef} />
                                </div>
                                <div className="p-2 border-top">
                                    <Form onSubmit={handleSendMessage}>
                                        <InputGroup>
                                            <Form.Control
                                                size="sm"
                                                placeholder="Reply..."
                                                value={inputValue}
                                                onChange={(e) => setInputValue(e.target.value)}
                                            />
                                            <Button size="sm" variant="dark" type="submit">Send</Button>
                                        </InputGroup>
                                    </Form>
                                </div>
                            </>
                        ) : (
                            <div className="flex-grow-1 d-flex align-items-center justify-content-center text-muted">Select a user to chat</div>
                        )}
                    </div>
                </Card.Body>
            </Card>
        );
    }

    // --- CLIENT UI ---
    return (
        <div style={{ position: 'fixed', bottom: '20px', right: '20px', zIndex: 1000 }}>
            {isOpen ? (
                <Card style={{ width: '350px', height: '450px', display: 'flex', flexDirection: 'column' }} className="shadow-lg">
                    <Card.Header className="bg-primary text-white d-flex justify-content-between align-items-center">
                        <span>💬 Support Chat</span>
                        <Button variant="link" className="text-white p-0" onClick={() => setIsOpen(false)}>X</Button>
                    </Card.Header>
                    <Card.Body style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column' }} className="bg-light">
                        <div className="flex-grow-1">
                            {/* Welcome Message */}
                            <div className="d-flex justify-content-start mb-3">
                                <div className="p-2 rounded bg-white border text-dark shadow-sm" style={{ maxWidth: '80%' }}>
                                    Hello! How can we help you today?
                                </div>
                            </div>

                            {(messages['support'] || []).map((msg, idx) => (
                                <div key={idx} className={`mb-2 d-flex ${msg.sender === 'me' ? 'justify-content-end' : 'justify-content-start'}`}>
                                    <div
                                        className={`p-2 rounded ${msg.sender === 'me' ? 'bg-primary text-white' : 'bg-white border text-dark shadow-sm'}`}
                                        style={{ maxWidth: '80%' }}
                                    >
                                        {msg.content || msg.text}
                                    </div>
                                </div>
                            ))}
                            <div ref={messagesEndRef} />
                        </div>
                    </Card.Body>
                    <Card.Footer className="bg-white">
                        <Form onSubmit={handleSendMessage}>
                            <InputGroup>
                                <Form.Control
                                    size="sm"
                                    placeholder="Type your message..."
                                    value={inputValue}
                                    onChange={(e) => setInputValue(e.target.value)}
                                    disabled={!isConnected}
                                />
                                <Button size="sm" variant="primary" type="submit" disabled={!isConnected}>➤</Button>
                            </InputGroup>
                            {!isConnected && <div className="text-danger small mt-1">Disconnected</div>}
                        </Form>
                    </Card.Footer>
                </Card>
            ) : (
                <Button
                    variant="primary"
                    className="rounded-circle p-0 shadow-lg d-flex align-items-center justify-content-center"
                    style={{ width: '60px', height: '60px', fontSize: '24px' }}
                    onClick={() => setIsOpen(true)}
                >
                    💬
                </Button>
            )}
        </div>
    );
};

export default ChatComponent;
