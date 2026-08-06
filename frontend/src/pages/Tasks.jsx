import { useEffect, useState, useCallback } from 'react';
import { Plus, Search, SlidersHorizontal, X } from 'lucide-react';
import toast from 'react-hot-toast';
import { taskAPI, userAPI } from '../api/endpoints';
import { useSocket } from '../context/SocketContext';
import TaskCard from '../components/TaskCard';
import TaskModal from '../components/TaskModal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import Loader from '../components/Loader';

const Tasks = () => {
  const [tasks, setTasks] = useState([]);
  const [pagination, setPagination] = useState({ total: 0, page: 1, pages: 1, limit: 9 });
  const [loading, setLoading] = useState(true);
  const [users, setUsers] = useState([]);
  const [filtersOpen, setFiltersOpen] = useState(false);

  const [filters, setFilters] = useState({
    search: '',
    status: '',
    priority: '',
    assignedTo: '',
    sortBy: 'createdAt',
    order: 'desc',
    page: 1,
  });

  const [modalOpen, setModalOpen] = useState(false);
  const [editingTask, setEditingTask] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const { taskEvents } = useSocket();

  const fetchTasks = useCallback(async () => {
    setLoading(true);
    try {
      const params = { ...filters, limit: pagination.limit };
      Object.keys(params).forEach((k) => params[k] === '' && delete params[k]);
      const { data } = await taskAPI.getTasks(params);
      setTasks(data.data);
      setPagination(data.pagination);
    } catch (err) {
      toast.error('Failed to load tasks');
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filters]);

  useEffect(() => {
    fetchTasks();
  }, [fetchTasks]);

  useEffect(() => {
    userAPI.getUsers({ limit: 100 }).then(({ data }) => setUsers(data.data));
  }, []);

  // Live-refresh the list when a task event arrives via socket
  useEffect(() => {
    if (taskEvents) fetchTasks();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [taskEvents]);

  const updateFilter = (key, value) => {
    setFilters((f) => ({ ...f, [key]: value, page: 1 }));
  };

  const clearFilters = () => {
    setFilters({
      search: '',
      status: '',
      priority: '',
      assignedTo: '',
      sortBy: 'createdAt',
      order: 'desc',
      page: 1,
    });
  };

  const openCreate = () => {
    setEditingTask(null);
    setModalOpen(true);
  };

  const openEdit = (task) => {
    setEditingTask(task);
    setModalOpen(true);
  };

  const confirmDelete = async () => {
    try {
      await taskAPI.deleteTask(deleteTarget._id);
      toast.success('Task deleted');
      setDeleteTarget(null);
      fetchTasks();
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete task');
    }
  };

  const activeFilterCount = ['status', 'priority', 'assignedTo'].filter((k) => filters[k]).length;

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-800">Tasks</h1>
          <p className="text-sm text-slate-500 mt-0.5">{pagination.total} total tasks</p>
        </div>
        <button className="btn-primary" onClick={openCreate}>
          <Plus size={16} /> New Task
        </button>
      </div>

      <div className="card p-4 space-y-3">
        <div className="flex gap-2">
          <div className="relative flex-1">
            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              className="input pl-9"
              placeholder="Search tasks by title or description..."
              value={filters.search}
              onChange={(e) => updateFilter('search', e.target.value)}
            />
          </div>
          <button
            onClick={() => setFiltersOpen((o) => !o)}
            className={`btn-secondary relative ${activeFilterCount > 0 ? 'border-primary-400 text-primary-700' : ''}`}
          >
            <SlidersHorizontal size={16} /> Filters
            {activeFilterCount > 0 && (
              <span className="absolute -top-1.5 -right-1.5 w-4 h-4 bg-primary-600 text-white text-[10px] rounded-full flex items-center justify-center">
                {activeFilterCount}
              </span>
            )}
          </button>
        </div>

        {filtersOpen && (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3 pt-2 border-t border-slate-100">
            <select className="input" value={filters.status} onChange={(e) => updateFilter('status', e.target.value)}>
              <option value="">All Statuses</option>
              <option value="todo">To Do</option>
              <option value="in-progress">In Progress</option>
              <option value="review">Review</option>
              <option value="done">Done</option>
            </select>

            <select className="input" value={filters.priority} onChange={(e) => updateFilter('priority', e.target.value)}>
              <option value="">All Priorities</option>
              <option value="low">Low</option>
              <option value="medium">Medium</option>
              <option value="high">High</option>
              <option value="urgent">Urgent</option>
            </select>

            <select className="input" value={filters.assignedTo} onChange={(e) => updateFilter('assignedTo', e.target.value)}>
              <option value="">Anyone</option>
              <option value="unassigned">Unassigned</option>
              {users.map((u) => (
                <option key={u._id} value={u._id}>
                  {u.name}
                </option>
              ))}
            </select>

            <select className="input" value={filters.sortBy} onChange={(e) => updateFilter('sortBy', e.target.value)}>
              <option value="createdAt">Sort: Created</option>
              <option value="dueDate">Sort: Due Date</option>
              <option value="priority">Sort: Priority</option>
              <option value="title">Sort: Title</option>
            </select>

            <select className="input" value={filters.order} onChange={(e) => updateFilter('order', e.target.value)}>
              <option value="desc">Descending</option>
              <option value="asc">Ascending</option>
            </select>

            {activeFilterCount > 0 && (
              <button onClick={clearFilters} className="col-span-2 sm:col-span-1 text-sm text-red-500 hover:underline flex items-center gap-1 justify-center">
                <X size={14} /> Clear filters
              </button>
            )}
          </div>
        )}
      </div>

      {loading ? (
        <Loader full size="lg" />
      ) : tasks.length === 0 ? (
        <div className="card p-12 text-center">
          <p className="text-slate-400">No tasks match your filters.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
          {tasks.map((task) => (
            <TaskCard
              key={task._id}
              task={task}
              canManage
              onEdit={openEdit}
              onDelete={setDeleteTarget}
            />
          ))}
        </div>
      )}

      <Pagination
        page={pagination.page}
        pages={pagination.pages}
        total={pagination.total}
        limit={pagination.limit}
        onPageChange={(p) => setFilters((f) => ({ ...f, page: p }))}
      />

      <TaskModal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        task={editingTask}
        onSaved={fetchTasks}
      />

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Task"
        message={`Are you sure you want to delete "${deleteTarget?.title}"? This action cannot be undone.`}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
};

export default Tasks;
