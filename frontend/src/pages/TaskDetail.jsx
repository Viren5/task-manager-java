import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { ArrowLeft, Calendar, Pencil, Send, Tag, Trash2, User } from 'lucide-react';
import toast from 'react-hot-toast';
import { taskAPI } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useSocket } from '../context/SocketContext';
import Avatar from '../components/Avatar';
import Loader from '../components/Loader';
import TaskModal from '../components/TaskModal';
import ConfirmDialog from '../components/ConfirmDialog';
import { STATUS_META, PRIORITY_META, formatDate, formatDateTime, timeAgo, isOverdue } from '../utils/helpers';

const TaskDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, isAdmin } = useAuth();
  const { taskEvents } = useSocket();

  const [task, setTask] = useState(null);
  const [loading, setLoading] = useState(true);
  const [comment, setComment] = useState('');
  const [posting, setPosting] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);

  const fetchTask = async () => {
    try {
      const { data } = await taskAPI.getTask(id);
      setTask(data.data);
    } catch (err) {
      toast.error('Task not found');
      navigate('/tasks');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTask();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  useEffect(() => {
    if (taskEvents?.task?._id === id || taskEvents?.task?._id === task?._id) fetchTask();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [taskEvents]);

  const handleComment = async (e) => {
    e.preventDefault();
    if (!comment.trim()) return;
    setPosting(true);
    try {
      const { data } = await taskAPI.addComment(id, comment.trim());
      setTask(data.data);
      setComment('');
    } catch (err) {
      toast.error('Failed to post comment');
    } finally {
      setPosting(false);
    }
  };

  const handleStatusChange = async (status) => {
    try {
      const { data } = await taskAPI.updateTask(id, { status });
      setTask(data.data);
      toast.success('Status updated');
    } catch (err) {
      toast.error('Failed to update status');
    }
  };

  const handleDelete = async () => {
    try {
      await taskAPI.deleteTask(id);
      toast.success('Task deleted');
      navigate('/tasks');
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete task');
    }
  };

  if (loading || !task) return <Loader full size="lg" />;

  const canManage =
    isAdmin || task.createdBy._id === user._id || task.assignedTo?._id === user._id;
  const overdue = isOverdue(task.dueDate, task.status);

  return (
    <div className="max-w-4xl mx-auto space-y-5">
      <button onClick={() => navigate(-1)} className="flex items-center gap-1 text-sm text-slate-500 hover:text-slate-700">
        <ArrowLeft size={16} /> Back
      </button>

      <div className="card p-6">
        <div className="flex items-start justify-between gap-4 flex-wrap">
          <div className="flex-1 min-w-0">
            <div className="flex items-center gap-2 flex-wrap mb-2">
              <span className={`badge ${STATUS_META[task.status].color}`}>{STATUS_META[task.status].label}</span>
              <span className={`badge ${PRIORITY_META[task.priority].color}`}>{PRIORITY_META[task.priority].label}</span>
              {overdue && <span className="badge bg-red-100 text-red-700">Overdue</span>}
            </div>
            <h1 className="text-xl font-bold text-slate-800">{task.title}</h1>
          </div>

          {canManage && (
            <div className="flex items-center gap-2">
              <button className="btn-secondary" onClick={() => setEditOpen(true)}>
                <Pencil size={14} /> Edit
              </button>
              <button className="btn-danger" onClick={() => setDeleteOpen(true)}>
                <Trash2 size={14} /> Delete
              </button>
            </div>
          )}
        </div>

        {task.description && (
          <p className="text-slate-600 mt-4 whitespace-pre-wrap">{task.description}</p>
        )}

        {task.tags?.length > 0 && (
          <div className="flex items-center gap-2 flex-wrap mt-4">
            <Tag size={14} className="text-slate-400" />
            {task.tags.map((t) => (
              <span key={t} className="badge bg-slate-100 text-slate-500">
                #{t}
              </span>
            ))}
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mt-6 pt-6 border-t border-slate-100">
          <div>
            <p className="text-xs text-slate-400 mb-1 flex items-center gap-1">
              <User size={12} /> Created by
            </p>
            <div className="flex items-center gap-2">
              <Avatar name={task.createdBy.name} src={task.createdBy.avatar} size="xs" />
              <span className="text-sm text-slate-700">{task.createdBy.name}</span>
            </div>
          </div>

          <div>
            <p className="text-xs text-slate-400 mb-1 flex items-center gap-1">
              <User size={12} /> Assigned to
            </p>
            {task.assignedTo ? (
              <div className="flex items-center gap-2">
                <Avatar name={task.assignedTo.name} src={task.assignedTo.avatar} size="xs" />
                <span className="text-sm text-slate-700">{task.assignedTo.name}</span>
              </div>
            ) : (
              <span className="text-sm text-slate-400 italic">Unassigned</span>
            )}
          </div>

          <div>
            <p className="text-xs text-slate-400 mb-1 flex items-center gap-1">
              <Calendar size={12} /> Due date
            </p>
            <span className={`text-sm ${overdue ? 'text-red-600 font-medium' : 'text-slate-700'}`}>
              {formatDate(task.dueDate)}
            </span>
          </div>
        </div>

        {canManage && (
          <div className="mt-6 pt-6 border-t border-slate-100">
            <p className="text-xs text-slate-400 mb-2">Quick status update</p>
            <div className="flex flex-wrap gap-2">
              {Object.entries(STATUS_META).map(([key, meta]) => (
                <button
                  key={key}
                  onClick={() => handleStatusChange(key)}
                  className={`badge cursor-pointer border ${
                    task.status === key ? `${meta.color} border-transparent` : 'bg-white text-slate-500 border-slate-200 hover:bg-slate-50'
                  }`}
                >
                  {meta.label}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      <div className="card p-6">
        <h3 className="font-semibold text-slate-800 mb-4">Comments ({task.comments?.length || 0})</h3>

        <form onSubmit={handleComment} className="flex items-start gap-3 mb-6">
          <Avatar name={user.name} src={user.avatar} size="sm" />
          <div className="flex-1 flex gap-2">
            <input
              className="input"
              placeholder="Write a comment..."
              value={comment}
              onChange={(e) => setComment(e.target.value)}
            />
            <button type="submit" className="btn-primary" disabled={posting || !comment.trim()}>
              <Send size={14} />
            </button>
          </div>
        </form>

        <div className="space-y-4">
          {task.comments?.length === 0 && (
            <p className="text-sm text-slate-400 text-center py-4">No comments yet. Be the first!</p>
          )}
          {[...(task.comments || [])].reverse().map((c) => (
            <div key={c._id} className="flex items-start gap-3">
              <Avatar name={c.user?.name} src={c.user?.avatar} size="sm" />
              <div className="flex-1">
                <div className="bg-slate-50 rounded-lg px-3 py-2">
                  <p className="text-sm font-medium text-slate-700">{c.user?.name}</p>
                  <p className="text-sm text-slate-600 mt-0.5">{c.text}</p>
                </div>
                <p className="text-xs text-slate-400 mt-1" title={formatDateTime(c.createdAt)}>
                  {timeAgo(c.createdAt)}
                </p>
              </div>
            </div>
          ))}
        </div>
      </div>

      <TaskModal open={editOpen} onClose={() => setEditOpen(false)} task={task} onSaved={fetchTask} />

      <ConfirmDialog
        open={deleteOpen}
        title="Delete Task"
        message={`Are you sure you want to delete "${task.title}"? This action cannot be undone.`}
        onConfirm={handleDelete}
        onCancel={() => setDeleteOpen(false)}
      />
    </div>
  );
};

export default TaskDetail;
