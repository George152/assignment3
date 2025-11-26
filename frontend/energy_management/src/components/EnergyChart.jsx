import React, { useState, useEffect, useRef } from 'react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';
import SockJS from 'sockjs-client';
import Stomp from 'stompjs';

const EnergyChart = ({ deviceId }) => {
    const [data, setData] = useState([]);
    const stompClientRef = useRef(null);

    useEffect(() => {
        const socket = new SockJS('http://localhost:8080/ws');
        const stompClient = Stomp.over(socket);
        stompClientRef.current = stompClient;

        stompClient.connect({}, (frame) => {
            console.log('Connected: ' + frame);
            stompClient.subscribe('/topic/measurements/' + deviceId, (message) => {
                const measurement = JSON.parse(message.body);
                setData(prevData => {
                    const newData = [...prevData, {
                        time: new Date(measurement.timestamp).toLocaleTimeString(),
                        consumption: measurement.consumption
                    }];
                    // Keep only last 20 data points
                    if (newData.length > 20) {
                        return newData.slice(newData.length - 20);
                    }
                    return newData;
                });
            });
        }, (error) => {
            console.error('STOMP error:', error);
        });

        return () => {
            if (stompClientRef.current) {
                stompClientRef.current.disconnect();
            }
        };
    }, [deviceId]);

    return (
        <div style={{ width: '100%', height: 400 }}>
            <h3>Real-time Energy Consumption for {deviceId}</h3>
            <ResponsiveContainer>
                <LineChart
                    data={data}
                    margin={{
                        top: 5,
                        right: 30,
                        left: 20,
                        bottom: 5,
                    }}
                >
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="time" />
                    <YAxis />
                    <Tooltip />
                    <Legend />
                    <Line type="monotone" dataKey="consumption" stroke="#8884d8" activeDot={{ r: 8 }} />
                </LineChart>
            </ResponsiveContainer>
        </div>
    );
};

export default EnergyChart;
