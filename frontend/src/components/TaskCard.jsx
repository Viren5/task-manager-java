import { Link } from 'react-router-dom';
import { Calendar, MessageSquare, Trash2, Pencil } from 'lucide-react';
import Avatar from './Avatar';
import { STATUS_META, PRIORITY_META, formatDate, isOverdue } from '../utils/helpers';

const TaskCard = ({ task, onEdit, onDelete, canManage }) => {
  const status = STATUS_META[task.status];
  const priority = PRIORITY_META[task.priority];
  const overdue = isOverdue(task.dueDate, task.status);

  return (
    <div className="card p-4 hover:shadow-md transition-shadow flex flex-col gap-3">
      <div className="flex items-start justify-between gap-2">
        <Link to={`/tasks/${task._id}`} className="font-semibold text-slate-800 hover:text-primary-700 line-clamp-2">
          {task.title}
        </Link>
        {canManage && (
          <div className="flex items-center gap-1 flex-shrink-0">
            <button onClick={() => onEdit(task)} className="p-1 text-slate-400 hover:text-primary-600">
              <Pencil size={14} />
            </button>
            <button onClick={() => onDelete(task)} className="p-1 text-slate-400 hover:text-red-600">
              <Trash2 size={14} />
            </button>
          </div>
        )}
      </div>

      {task.description && (
        <p className="text-sm text-slate-500 line-clamp-2">{task.description}</p>
      )}

      <div className="flex flex-wrap items-center gap-1.5">
        <span className={`badge ${status.color}`}>
          <span className={`w-1.5 h-1.5 rounded-full ${status.dot} mr-1.5`} />
          {status.label}
        </span>
        <span className={`badge ${priority.color}`}>{priority.label}</span>
        {task.tags?.map((tag) => (
          <span key={tag} className="badge bg-slate-100 text-slate-500">
            #{tag}
          </span>
        ))}
      </div>

      <div className="flex items-center justify-between pt-2 border-t border-slate-100">
        <div className="flex items-center gap-2">
          {task.assignedTo ? (
            <div className="flex items-center gap-1.5">
              <Avatar name={task.assignedTo.name} src={task.assignedTo.avatar} size="xs" />
              <span className="text-xs text-slate-500">{task.assignedTo.name}</span>
            </div>
          ) : (
            <span className="text-xs text-slate-400 italic">Unassigned</span>
          )}
        </div>

        <div className="flex items-center gap-3 text-xs text-slate-400">
          {task.comments?.length > 0 && (
            <span className="flex items-center gap-1">
              <MessageSquare size={12} /> {task.comments.length}
            </span>
          )}
          {task.dueDate && (
            <span className={`flex items-center gap-1 ${overdue ? 'text-red-500 font-medium' : ''}`}>
              <Calendar size={12} /> {formatDate(task.dueDate)}
            </span>
          )}
        </div>
      </div>
    </div>
  );
};

export default TaskCard;
