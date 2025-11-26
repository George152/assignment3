import React, { useState, useEffect } from 'react';
import { Container, Form, Alert, Button, Spinner } from 'react-bootstrap';
import { useParams, useNavigate } from 'react-router-dom';
import {
    Chart as ChartJS,
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    Title,
    Tooltip,
    Legend,
} from 'chart.js';
import { Line } from 'react-chartjs-2';
import axios from 'axios';

ChartJS.register(
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    Title,
    Tooltip,
    Legend
);

const DeviceHistoryPage = () => {
    const { deviceId } = useParams();
    const navigate = useNavigate();

    // Initialize with LOCAL date string (YYYY-MM-DD)
    const [selectedDate, setSelectedDate] = useState(() => {
        const now = new Date();
        const year = now.getFullYear();
        const month = String(now.getMonth() + 1).padStart(2, '0');
        const day = String(now.getDate()).padStart(2, '0');
        return `${year}-${month}-${day}`;
    });

    const [chartData, setChartData] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');

    useEffect(() => {
        fetchData();

        // WebSocket Connection
        const ws = new WebSocket(`ws://localhost:8084/ws/${deviceId}`);

        ws.onopen = () => {
            console.log('Connected to WebSocket');
        };

        ws.onmessage = (event) => {
            try {
                const message = JSON.parse(event.data);
                console.log('Received WebSocket message:', message);

                // Check if message belongs to this device (double check)
                if (message.device_id === deviceId) {
                    const timestamp = new Date(message.timestamp);

                    // Extract LOCAL date from message timestamp
                    const year = timestamp.getFullYear();
                    const month = String(timestamp.getMonth() + 1).padStart(2, '0');
                    const day = String(timestamp.getDate()).padStart(2, '0');
                    const messageDate = `${year}-${month}-${day}`;

                    if (messageDate === selectedDate) {
                        const hour = timestamp.getHours();
                        console.log(`Processing update -> Timestamp: ${timestamp.toISOString()}, Local Hour: ${hour}, Consumption: ${message.consumption}`);
                        const consumption = message.consumption;

                        setChartData(prevData => {
                            if (!prevData) return null;

                            const newDatasets = [...prevData.datasets];
                            const newData = [...newDatasets[0].data];

                            // Add to existing value for that hour
                            newData[hour] = (newData[hour] || 0) + consumption;
                            newDatasets[0].data = newData;

                            return {
                                ...prevData,
                                datasets: newDatasets
                            };
                        });
                    }
                }
            } catch (error) {
                console.error('Error parsing WebSocket message:', error);
            }
        };

        ws.onclose = () => {
            console.log('Disconnected from WebSocket');
        };

        return () => {
            ws.close();
        };
    }, [selectedDate, deviceId]);

    const fetchData = async () => {
        setLoading(true);
        setError('');
        try {
            const response = await axios.get(`http://localhost:8084/monitoring/history`, {
                params: {
                    device_id: deviceId,
                    date: selectedDate
                }
            });

            const data = response.data;

            // Process data for chart
            // Create array of 24 hours
            const hours = Array.from({ length: 24 }, (_, i) => i);
            const energyValues = new Array(24).fill(0);

            data.forEach(record => {
                const date = new Date(record.timestamp);
                const hour = date.getHours();
                energyValues[hour] = record.energy_value;
            });

            setChartData({
                labels: hours.map(h => `${h}:00`),
                datasets: [
                    {
                        label: 'Energy Consumption (kWh)',
                        data: energyValues,
                        borderColor: 'rgb(53, 162, 235)',
                        backgroundColor: 'rgba(53, 162, 235, 0.5)',
                        tension: 0.3
                    },
                ],
            });

        } catch (err) {
            console.error("Error fetching history:", err);
            setError('Failed to load history data. Please try again later.');
            setChartData(null);
        } finally {
            setLoading(false);
        }
    };

    const options = {
        responsive: true,
        plugins: {
            legend: {
                position: 'top',
            },
            title: {
                display: true,
                text: `Hourly Energy Consumption for ${selectedDate}`,
            },
        },
        scales: {
            y: {
                beginAtZero: true,
                title: {
                    display: true,
                    text: 'Energy (kWh)'
                }
            },
            x: {
                title: {
                    display: true,
                    text: 'Hour of Day'
                }
            }
        }
    };

    return (
        <Container className="py-5">
            <Button variant="outline-secondary" className="mb-4" onClick={() => navigate('/client')}>
                &larr; Back to Devices
            </Button>

            <h2 className="mb-4">Device History</h2>

            <div className="mb-4" style={{ maxWidth: '300px' }}>
                <Form.Label>Select Date</Form.Label>
                <Form.Control
                    type="date"
                    value={selectedDate}
                    onChange={(e) => setSelectedDate(e.target.value)}
                />
            </div>

            {error && <Alert variant="danger">{error}</Alert>}

            {loading ? (
                <div className="text-center py-5">
                    <Spinner animation="border" variant="primary" />
                </div>
            ) : (
                <div className="bg-white p-4 rounded shadow-sm">
                    {chartData ? <Line options={options} data={chartData} /> : <p className="text-center text-muted">No data available</p>}
                </div>
            )}
        </Container>
    );
};

export default DeviceHistoryPage;
