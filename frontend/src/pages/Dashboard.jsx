import { useEffect, useState } from 'react';
import {
  ListChecks,
  Clock,
  AlertTriangle,
  CheckCircle2,
  UserX,
  Users,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
  CartesianGrid,
} from 'recharts';
import { Link } from 'react-router-dom';
import { dashboardAPI } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useSocket } from '../context/SocketContext';
import StatCard from '../components/StatCard';
import Loader from '../components/Loader';
import Avatar from '../components/Avatar';
import { STATUS_META, PRIORITY_META, formatDate, timeAgo } from '../utils/helpers';

const STATUS_COLORS = { todo: '#94a3b8', 'in-progress': '#3b82f6', review: '#f59e0b', done: '#22c55e' };
const PRIORITY_COLORS = { low: '#94a3b8', medium: '#3b82f6', high: '#f97316', urgent: '#ef4444' };

const Dashboard = () => {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const { user, isAdmin } = useAuth();
  const { taskEvents } = useSocket();

  const fetchStats = async () => {
    try {
      const { data } = await dashboardAPI.getStats();
      setStats(data.data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStats();
  }, []);

  // Refresh stats live when tasks change elsewhere
  useEffect(() => {
    if (taskEvents) fetchStats();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [taskEvents]);

  if (loading || !stats) return <Loader full size="lg" />;

  const statusData = Object.entries(stats.statusBreakdown).map(([key, value]) => ({
    name: STATUS_META[key].label,
    value,
    key,
  }));

  const priorityData = Object.entries(stats.priorityBreakdown).map(([key, value]) => ({
    name: PRIORITY_META[key].label,
    value,
    key,
  }));

  const trendData = stats.completedTrend.map((d) => ({
    date: formatDate(d.date).slice(0, 6),
    completed: d.count,
  }));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-800">
          Welcome back, {user?.name?.split(' ')[0]} 👋
        </h1>
        <p className="text-slate-500 text-sm mt-1">
          Here's what's happening with your tasks today.
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Total Tasks" value={stats.totalTasks} icon={ListChecks} color="bg-primary-50 text-primary-600" />
        <StatCard label="My Tasks" value={stats.myTasksCount} icon={CheckCircle2} color="bg-green-50 text-green-600" />
        <StatCard label="Overdue" value={stats.overdueCount} icon={AlertTriangle} color="bg-red-50 text-red-600" />
        <StatCard label="Unassigned" value={stats.unassignedCount} icon={UserX} color="bg-amber-50 text-amber-600" />
      </div>

      {isAdmin && stats.totalUsers !== undefined && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <StatCard label="Team Members" value={stats.totalUsers} icon={Users} color="bg-indigo-50 text-indigo-600" />
          <StatCard label="In Progress" value={stats.statusBreakdown['in-progress']} icon={Clock} color="bg-blue-50 text-blue-600" />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card p-5">
          <h3 className="font-semibold text-slate-800 mb-4">Tasks by Status</h3>
          <ResponsiveContainer width="100%" height={260}>
            <PieChart>
              <Pie data={statusData} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={90} label>
                {statusData.map((entry) => (
                  <Cell key={entry.key} fill={STATUS_COLORS[entry.key]} />
                ))}
              </Pie>
              <Tooltip />
              <Legend />
            </PieChart>
          </ResponsiveContainer>
        </div>

        <div className="card p-5">
          <h3 className="font-semibold text-slate-800 mb-4">Tasks by Priority</h3>
          <ResponsiveContainer width="100%" height={260}>
            <BarChart data={priorityData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
              <XAxis dataKey="name" tick={{ fontSize: 12 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
              <Tooltip />
              <Bar dataKey="value" radius={[6, 6, 0, 0]}>
                {priorityData.map((entry) => (
                  <Cell key={entry.key} fill={PRIORITY_COLORS[entry.key]} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="card p-5">
        <h3 className="font-semibold text-slate-800 mb-4">Tasks Completed (Last 7 Days)</h3>
        <ResponsiveContainer width="100%" height={220}>
          <BarChart data={trendData}>
            <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
            <XAxis dataKey="date" tick={{ fontSize: 12 }} />
            <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
            <Tooltip />
            <Bar dataKey="completed" fill="#4f46e5" radius={[6, 6, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      </div>

      <div className="card p-5">
        <div className="flex items-center justify-between mb-4">
          <h3 className="font-semibold text-slate-800">Recent Tasks</h3>
          <Link to="/tasks" className="text-sm text-primary-600 hover:underline">
            View all
          </Link>
        </div>
        <div className="space-y-3">
          {stats.recentTasks.length === 0 && (
            <p className="text-sm text-slate-400 text-center py-6">No tasks yet</p>
          )}
          {stats.recentTasks.map((task) => (
            <Link
              to={`/tasks/${task._id}`}
              key={task._id}
              className="flex items-center justify-between p-3 rounded-lg hover:bg-slate-50 border border-slate-100"
            >
              <div className="flex items-center gap-3 min-w-0">
                <span className={`badge ${STATUS_META[task.status].color} flex-shrink-0`}>
                  {STATUS_META[task.status].label}
                </span>
                <span className="text-sm font-medium text-slate-700 truncate">{task.title}</span>
              </div>
              <div className="flex items-center gap-3 flex-shrink-0">
                {task.assignedTo && <Avatar name={task.assignedTo.name} src={task.assignedTo.avatar} size="xs" />}
                <span className="text-xs text-slate-400">{timeAgo(task.createdAt)}</span>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
