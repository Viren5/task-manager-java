import { useEffect, useRef, useState } from 'react';
import { Bell, Check, Trash2 } from 'lucide-react';
import { notificationAPI } from '../api/endpoints';
import { useSocket } from '../context/SocketContext';
import { timeAgo } from '../utils/helpers';
import { Link } from 'react-router-dom';

const NotificationBell = () => {
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(false);
  const ref = useRef(null);
  const { notifications: liveNotifications } = useSocket();

  const fetchNotifications = async () => {
    setLoading(true);
    try {
      const { data } = await notificationAPI.getNotifications({ limit: 10 });
      setItems(data.data);
      setUnreadCount(data.unreadCount);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchNotifications();
    const interval = setInterval(fetchNotifications, 30000);
    return () => clearInterval(interval);
  }, []);

  // Prepend any newly-arrived live notifications
  useEffect(() => {
    if (liveNotifications.length === 0) return;
    setItems((prev) => {
      const ids = new Set(prev.map((p) => p._id));
      const fresh = liveNotifications.filter((n) => !ids.has(n._id));
      return [...fresh, ...prev].slice(0, 10);
    });
    setUnreadCount((c) => c + liveNotifications.length);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [liveNotifications]);

  useEffect(() => {
    const handleClickOutside = (e) => {
      if (ref.current && !ref.current.contains(e.target)) setOpen(false);
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const markRead = async (id) => {
    await notificationAPI.markAsRead(id);
    setItems((prev) => prev.map((n) => (n._id === id ? { ...n, isRead: true } : n)));
    setUnreadCount((c) => Math.max(0, c - 1));
  };

  const markAllRead = async () => {
    await notificationAPI.markAllAsRead();
    setItems((prev) => prev.map((n) => ({ ...n, isRead: true })));
    setUnreadCount(0);
  };

  const remove = async (id) => {
    await notificationAPI.deleteNotification(id);
    setItems((prev) => prev.filter((n) => n._id !== id));
  };

  return (
    <div className="relative" ref={ref}>
      <button
        onClick={() => setOpen((o) => !o)}
        className="relative p-2 rounded-lg hover:bg-slate-100 text-slate-600"
      >
        <Bell size={20} />
        {unreadCount > 0 && (
          <span className="absolute top-0.5 right-0.5 w-4 h-4 flex items-center justify-center bg-red-500 text-white text-[10px] rounded-full">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 mt-2 w-80 max-h-[28rem] overflow-y-auto card z-50">
          <div className="flex items-center justify-between px-4 py-3 border-b border-slate-100">
            <h3 className="font-semibold text-sm text-slate-800">Notifications</h3>
            {unreadCount > 0 && (
              <button onClick={markAllRead} className="text-xs text-primary-600 hover:underline">
                Mark all read
              </button>
            )}
          </div>

          {loading ? (
            <p className="text-center text-sm text-slate-400 py-6">Loading...</p>
          ) : items.length === 0 ? (
            <p className="text-center text-sm text-slate-400 py-6">No notifications yet</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {items.map((n) => (
                <li
                  key={n._id}
                  className={`px-4 py-3 text-sm flex items-start gap-2 ${
                    !n.isRead ? 'bg-primary-50/50' : ''
                  }`}
                >
                  <div className="flex-1">
                    <Link
                      to={n.task ? `/tasks/${n.task._id}` : '#'}
                      onClick={() => setOpen(false)}
                      className="text-slate-700 hover:text-primary-700"
                    >
                      {n.message}
                    </Link>
                    <p className="text-xs text-slate-400 mt-1">{timeAgo(n.createdAt)}</p>
                  </div>
                  <div className="flex flex-col gap-1">
                    {!n.isRead && (
                      <button
                        title="Mark as read"
                        onClick={() => markRead(n._id)}
                        className="text-slate-400 hover:text-green-600"
                      >
                        <Check size={14} />
                      </button>
                    )}
                    <button
                      title="Delete"
                      onClick={() => remove(n._id)}
                      className="text-slate-400 hover:text-red-600"
                    >
                      <Trash2 size={14} />
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  );
};

export default NotificationBell;
