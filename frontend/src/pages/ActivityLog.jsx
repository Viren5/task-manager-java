import { useEffect, useState } from 'react';
import { activityAPI } from '../api/endpoints';
import Avatar from '../components/Avatar';
import Loader from '../components/Loader';
import Pagination from '../components/Pagination';
import { timeAgo, formatDateTime } from '../utils/helpers';

const ActivityLog = () => {
  const [logs, setLogs] = useState([]);
  const [pagination, setPagination] = useState({ total: 0, page: 1, pages: 1, limit: 15 });
  const [loading, setLoading] = useState(true);

  const fetchLogs = async (page = 1) => {
    setLoading(true);
    try {
      const { data } = await activityAPI.getLogs({ page, limit: 15 });
      setLogs(data.data);
      setPagination(data.pagination);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchLogs(1);
  }, []);

  return (
    <div className="max-w-3xl mx-auto space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-800">Activity Log</h1>
        <p className="text-sm text-slate-500 mt-0.5">Track recent actions across the workspace</p>
      </div>

      {loading ? (
        <Loader full size="lg" />
      ) : (
        <div className="card p-6">
          {logs.length === 0 ? (
            <p className="text-sm text-slate-400 text-center py-8">No activity recorded yet</p>
          ) : (
            <ul className="space-y-5">
              {logs.map((log) => (
                <li key={log._id} className="flex items-start gap-3">
                  <Avatar name={log.user?.name} src={log.user?.avatar} size="sm" />
                  <div className="flex-1 border-b border-slate-100 pb-4">
                    <p className="text-sm text-slate-700">
                      <span className="font-medium">{log.user?.name}</span>{' '}
                      <span className="text-slate-500">{log.action.toLowerCase()}</span>
                    </p>
                    {log.details && <p className="text-xs text-slate-500 mt-0.5">{log.details}</p>}
                    <p className="text-xs text-slate-400 mt-1" title={formatDateTime(log.createdAt)}>
                      {timeAgo(log.createdAt)}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}

          <Pagination
            page={pagination.page}
            pages={pagination.pages}
            total={pagination.total}
            limit={pagination.limit}
            onPageChange={(p) => fetchLogs(p)}
          />
        </div>
      )}
    </div>
  );
};

export default ActivityLog;
