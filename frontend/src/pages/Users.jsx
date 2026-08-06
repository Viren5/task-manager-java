import { useEffect, useState } from 'react';
import { Search, Shield, ShieldOff, Trash2, UserCheck, UserX } from 'lucide-react';
import toast from 'react-hot-toast';
import { userAPI } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useSocket } from '../context/SocketContext';
import Avatar from '../components/Avatar';
import Loader from '../components/Loader';
import Pagination from '../components/Pagination';
import ConfirmDialog from '../components/ConfirmDialog';
import { formatDate } from '../utils/helpers';

const Users = () => {
  const [users, setUsers] = useState([]);
  const [pagination, setPagination] = useState({ total: 0, page: 1, pages: 1, limit: 12 });
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [deleteTarget, setDeleteTarget] = useState(null);
  const { user: currentUser } = useAuth();
  const { onlineUserIds } = useSocket();

  const fetchUsers = async (page = 1) => {
    setLoading(true);
    try {
      const { data } = await userAPI.getUsers({ page, limit: 12, search });
      setUsers(data.data);
      setPagination(data.pagination);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const timeout = setTimeout(() => fetchUsers(1), 300);
    return () => clearTimeout(timeout);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [search]);

  const toggleRole = async (u) => {
    const newRole = u.role === 'admin' ? 'member' : 'admin';
    try {
      await userAPI.updateUser(u._id, { role: newRole });
      toast.success(`${u.name} is now ${newRole === 'admin' ? 'an admin' : 'a member'}`);
      fetchUsers(pagination.page);
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to update role');
    }
  };

  const toggleActive = async (u) => {
    try {
      await userAPI.updateUser(u._id, { isActive: !u.isActive });
      toast.success(`${u.name} has been ${u.isActive ? 'deactivated' : 'activated'}`);
      fetchUsers(pagination.page);
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to update status');
    }
  };

  const confirmDelete = async () => {
    try {
      await userAPI.deleteUser(deleteTarget._id);
      toast.success('User removed');
      setDeleteTarget(null);
      fetchUsers(pagination.page);
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete user');
    }
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-800">Team</h1>
        <p className="text-sm text-slate-500 mt-0.5">{pagination.total} members</p>
      </div>

      <div className="relative">
        <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
        <input
          className="input pl-9 max-w-sm"
          placeholder="Search by name or email..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {loading ? (
        <Loader full size="lg" />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {users.map((u) => {
            const online = onlineUserIds.includes(u._id);
            return (
              <div key={u._id} className="card p-5">
                <div className="flex items-start justify-between">
                  <div className="flex items-center gap-3">
                    <Avatar name={u.name} src={u.avatar} size="md" online={online} />
                    <div>
                      <p className="font-medium text-slate-800">{u.name}</p>
                      <p className="text-xs text-slate-500">{u.email}</p>
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-2 mt-3">
                  <span className={`badge ${u.role === 'admin' ? 'bg-purple-100 text-purple-700' : 'bg-slate-100 text-slate-600'} capitalize`}>
                    {u.role}
                  </span>
                  <span className={`badge ${u.isActive ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'}`}>
                    {u.isActive ? 'Active' : 'Deactivated'}
                  </span>
                </div>

                <p className="text-xs text-slate-400 mt-2">Joined {formatDate(u.createdAt)}</p>

                {u._id !== currentUser._id && (
                  <div className="flex items-center gap-2 mt-4 pt-4 border-t border-slate-100">
                    <button
                      onClick={() => toggleRole(u)}
                      className="btn-secondary flex-1 text-xs py-1.5"
                      title={u.role === 'admin' ? 'Demote to member' : 'Promote to admin'}
                    >
                      {u.role === 'admin' ? <ShieldOff size={13} /> : <Shield size={13} />}
                      {u.role === 'admin' ? 'Demote' : 'Promote'}
                    </button>
                    <button
                      onClick={() => toggleActive(u)}
                      className="btn-secondary flex-1 text-xs py-1.5"
                    >
                      {u.isActive ? <UserX size={13} /> : <UserCheck size={13} />}
                      {u.isActive ? 'Deactivate' : 'Activate'}
                    </button>
                    <button
                      onClick={() => setDeleteTarget(u)}
                      className="btn-danger text-xs py-1.5 px-2.5"
                    >
                      <Trash2 size={13} />
                    </button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      <Pagination
        page={pagination.page}
        pages={pagination.pages}
        total={pagination.total}
        limit={pagination.limit}
        onPageChange={(p) => fetchUsers(p)}
      />

      <ConfirmDialog
        open={!!deleteTarget}
        title="Remove User"
        message={`Are you sure you want to remove "${deleteTarget?.name}"? This action cannot be undone.`}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
};

export default Users;
