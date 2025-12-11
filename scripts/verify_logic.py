import sys
import os
import json
import unittest
from unittest.mock import MagicMock, patch
from datetime import datetime, timedelta

# Mock libraries BEFORE importing modules under test
sys.modules['pika'] = MagicMock()
sys.modules['flask'] = MagicMock()
sys.modules['fastapi'] = MagicMock()
sys.modules['uvicorn'] = MagicMock()
sys.modules['websockets'] = MagicMock()
sys.modules['websocket_manager'] = MagicMock() # Mock this to avoid importing it

# Mock SQLAlchemy
mock_sqlalchemy = MagicMock()
sys.modules['sqlalchemy'] = mock_sqlalchemy
sys.modules['sqlalchemy.orm'] = MagicMock()
sys.modules['sqlalchemy.ext.declarative'] = MagicMock()
sys.modules['sqlalchemy.dialects.postgresql'] = MagicMock()

# Setup SQLAlchemy mocks to allow class definitions
Base = MagicMock()
sys.modules['sqlalchemy.ext.declarative'].declarative_base.return_value = Base
sys.modules['database'] = MagicMock()
sys.modules['database'].Base = Base

# Add paths to sys.path
cwd = os.getcwd()
# Assuming script is in scripts/ folder, go up one level then to target
base_dir = os.path.dirname(os.path.abspath(__file__))
project_root = os.path.join(base_dir, "..")
generator_path = os.path.join(project_root, 'simulator')
monitoring_path = os.path.join(project_root, 'backend', 'monitoring_service')

# Now import modules under test
try:
    # Import simulator from generator
    sys.path.insert(0, generator_path)
    from simulator import simulate_device, active_simulations
    
    # Remove generator from path to avoid collision with consumer.py
    sys.path.remove(generator_path)
    # Also remove from sys.modules if it was imported as 'consumer' by mistake (unlikely if we didn't import it yet)
    if 'consumer' in sys.modules:
        del sys.modules['consumer']

    # Import consumer from monitoring_service_python
    sys.path.insert(0, monitoring_path)
    from consumer import process_device_data
    
    from models import HourlyConsumption, Device
    
    # Configure mocks to have attributes used in queries
    HourlyConsumption.device_id = MagicMock()
    HourlyConsumption.timestamp = MagicMock()
    HourlyConsumption.energy_value = MagicMock()
    
    def create_hourly_consumption(**kwargs):
        m = MagicMock()
        for k, v in kwargs.items():
            setattr(m, k, v)
        return m
    
    HourlyConsumption.side_effect = create_hourly_consumption
    
    Device.id = MagicMock()
    Device.max_consumption = MagicMock()
    
except ImportError as e:
    print(f"Import failed: {e}")
    sys.exit(1)
except Exception as e:
    print(f"Error during imports: {e}")
    sys.exit(1)

class TestMonitoringSystem(unittest.TestCase):
    
    def test_simulator_timestamps(self):
        print("\nTesting Simulator Timestamps...")
        device_id = "test_device_1"
        active_simulations[device_id] = True
        
        mock_channel = MagicMock()
        
        published_messages = []
        
        def side_effect(exchange, routing_key, body):
            published_messages.append(json.loads(body))
            if len(published_messages) >= 3:
                active_simulations[device_id] = False
        
        mock_channel.basic_publish.side_effect = side_effect
        
        # Run simulation
        with patch('time.sleep', return_value=None):
            simulate_device(device_id, channel=mock_channel)
            
        self.assertEqual(len(published_messages), 3)
        
        # Verify timestamps
        t1 = datetime.fromisoformat(published_messages[0]['timestamp'])
        t2 = datetime.fromisoformat(published_messages[1]['timestamp'])
        t3 = datetime.fromisoformat(published_messages[2]['timestamp'])
        
        print(f"Timestamp 1: {t1}")
        print(f"Timestamp 2: {t2}")
        print(f"Timestamp 3: {t3}")
        
        diff1 = t2 - t1
        diff2 = t3 - t2
        
        # Should be exactly 10 minutes
        self.assertEqual(diff1, timedelta(minutes=10))
        self.assertEqual(diff2, timedelta(minutes=10))
        print("Timestamp verification PASSED")

    def test_aggregation_logic(self):
        try:
            mock_db = MagicMock()
            device_id = "test_device_2"
            
            # Case 1: New hourly record
            data1 = {
                "device_id": device_id,
                "timestamp": "2023-10-27T10:05:00",
                "consumption": 50.0
            }
            
            # Mock query return None (no existing record)
            # db.query(HourlyConsumption).filter(...).first()
            # 1. Check existing hourly record -> None
            # 2. Check device existence -> Device
            # 3. Check max consumption -> Device
            mock_device = MagicMock(id=device_id)
            mock_device.max_consumption = 100.0
            mock_db.query.return_value.filter.return_value.first.side_effect = [None, mock_device, mock_device] 
            
            process_device_data(mock_db, data1)
            
            # Verify add was called
            args, _ = mock_db.add.call_args
            record = args[0]
            # Since HourlyConsumption is a mock, we can't check isinstance easily if it's a MagicMock
            # But we can check attributes
            self.assertEqual(record.energy_value, 50.0)
            self.assertEqual(record.timestamp, datetime(2023, 10, 27, 10, 0, 0))
            
            # Case 2: Update existing record
            data2 = {
                "device_id": device_id,
                "timestamp": "2023-10-27T10:15:00", # Same hour
                "consumption": 30.0
            }
            
            # Create a mock object that behaves like an HourlyConsumption record
            existing_record = MagicMock()
            existing_record.energy_value = 50.0
            existing_record.timestamp = datetime(2023, 10, 27, 10, 0, 0)
            existing_record.device_id = device_id
            
            # Reset mock
            mock_db.reset_mock()
            # 1. Check existing hourly record -> existing_record
            # 2. Check max consumption -> Device
            mock_device_update = MagicMock(id=device_id)
            mock_device_update.max_consumption = 100.0
            mock_db.query.return_value.filter.return_value.first.side_effect = [existing_record, mock_device_update]
            
            process_device_data(mock_db, data2)
            
            self.assertEqual(existing_record.energy_value, 80.0) # 50 + 30
        except Exception as e:
            with open('error.log', 'w') as f:
                f.write(f"Exception: {e}\n")
                import traceback
                traceback.print_exc(file=f)
            raise e

    def test_unknown_device(self):
        print("\nTesting Unknown Device Logic...")
        mock_db = MagicMock()
        device_id = "unknown_device_id"
        
        data = {
            "device_id": device_id,
            "timestamp": "2023-10-27T10:05:00",
            "consumption": 50.0
        }
        
        # Mock query return None for Device check
        # Logic in consumer.py:
        # 1. Check existing hourly record -> None (so it goes to else block)
        # 2. Check device existence -> None (so it returns early)
        
        mock_db.query.return_value.filter.return_value.first.side_effect = [None, None]
        
        process_device_data(mock_db, data)
        
        # Verify db.add was NOT called
        mock_db.add.assert_not_called()
        print("Unknown device check PASSED")

if __name__ == '__main__':
    suite = unittest.TestLoader().loadTestsFromTestCase(TestMonitoringSystem)
    unittest.TextTestRunner(verbosity=2).run(suite)
