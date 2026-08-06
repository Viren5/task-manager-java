import { createContext, useContext, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import toast from 'react-hot-toast';
import { useAuth } from './AuthContext';

const SocketContext = createContext(null);

// VITE_SOCKET_URL points at the backend root (e.g. http://localhost:5000);
// the Java backend exposes its SockJS/STOMP endpoint at /ws under that root.
const SOCKET_URL = import.meta.env.VITE_SOCKET_URL || 'http://localhost:5000';

export const SocketProvider = ({ children }) => {
  const { user } = useAuth();
  const clientRef = useRef(null);
  const [connected, setConnected] = useState(false);
  const [onlineUserIds, setOnlineUserIds] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [taskEvents, setTaskEvents] = useState(null); // last task event payload

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!user || !token) {
      if (clientRef.current) {
        clientRef.current.deactivate();
        clientRef.current = null;
      }
      setConnected(false);
      return;
    }

    const client = new Client({
      webSocketFactory: () => new SockJS(`${SOCKET_URL}/ws`),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,

      onConnect: () => {
        setConnected(true);

        // Private notifications for this user
        client.subscribe('/user/queue/notifications', (message) => {
          const notification = JSON.parse(message.body);
          setNotifications((prev) => [notification, ...prev]);
          toast(notification.message, { icon: '🔔' });
        });

        // Broadcast task lifecycle events
        client.subscribe('/topic/tasks', (message) => {
          const payload = JSON.parse(message.body);
          setTaskEvents({ type: payload.type, task: payload.task });
        });

        // Who else is currently online
        client.subscribe('/topic/presence', (message) => {
          const payload = JSON.parse(message.body);
          setOnlineUserIds(payload.onlineUserIds || []);
        });
      },

      onDisconnect: () => setConnected(false),
      onWebSocketClose: () => setConnected(false),
      onStompError: () => setConnected(false),
    });

    client.activate();
    clientRef.current = client;

    return () => {
      client.deactivate();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?._id]);

  return (
    <SocketContext.Provider
      value={{
        socket: clientRef.current,
        connected,
        onlineUserIds,
        notifications,
        setNotifications,
        taskEvents,
      }}
    >
      {children}
    </SocketContext.Provider>
  );
};

export const useSocket = () => {
  const ctx = useContext(SocketContext);
  if (!ctx) throw new Error('useSocket must be used within a SocketProvider');
  return ctx;
};
