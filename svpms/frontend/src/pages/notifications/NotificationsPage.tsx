import React, { useEffect, useState, useCallback } from 'react';
import { toast } from 'react-toastify';
import { notifAPI } from '../../services/api';
import { Notification } from '../../types';
import { Spinner, EmptyState, Pagination, PageHeader, fmt } from '../../components/common/SharedComponents';

const TYPE_ICON: Record<string, { icon: string; color: string }> = {
  VENDOR_APPROVED: { icon: 'bi-person-check-fill', color: '#22c55e' },
  VENDOR_REJECTED: { icon: 'bi-person-x-fill', color: '#ef4444' },
  RFQ_ASSIGNED: { icon: 'bi-file-earmark-text-fill', color: '#3b82f6' },
  RFQ_AWARDED: { icon: 'bi-trophy-fill', color: '#f59e0b' },
  RFQ_CLOSED: { icon: 'bi-file-earmark-x-fill', color: '#6b7280' },
  PO_ISSUED: { icon: 'bi-bag-check-fill', color: '#06b6d4' },
  COMPLIANCE_EXPIRY: { icon: 'bi-exclamation-triangle-fill', color: '#ef4444' },
  GENERAL: { icon: 'bi-bell-fill', color: '#6b7280' },
  ACCOUNT_LOCKED: { icon: 'bi-lock-fill', color: '#ef4444' },
};

const NotificationsPage: React.FC = () => {
  const [notifs, setNotifs] = useState<Notification[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [total, setTotal] = useState(0);
  const [markingAll, setMarkingAll] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await notifAPI.getAll({ page, size: 20 });
      const d = res.data.data;
      setNotifs(d.content); setTotalPages(d.totalPages); setTotal(d.totalElements);
    } catch { toast.error('Failed to load notifications'); }
    finally { setLoading(false); }
  }, [page]);

  useEffect(() => { load(); }, [load]);

  const markRead = async (id: number) => {
    try {
      await notifAPI.markRead(id);
      setNotifs(prev => prev.map(n => n.id === id ? { ...n, isRead: true } : n));
    } catch { /* silent */ }
  };

  const markAllRead = async () => {
    setMarkingAll(true);
    try {
      await notifAPI.markAllRead();
      setNotifs(prev => prev.map(n => ({ ...n, isRead: true })));
      toast.success('All notifications marked as read');
    } catch { toast.error('Failed'); }
    finally { setMarkingAll(false); }
  };

  const unread = notifs.filter(n => !n.isRead).length;

  return (
    <div>
      <PageHeader title="Notifications" subtitle={`${total} total · ${unread} unread`}
        actions={unread > 0 ? (
          <button className="btn btn-secondary btn-sm" onClick={markAllRead} disabled={markingAll}>
            <i className="bi bi-check2-all" /> {markingAll ? 'Marking...' : 'Mark all read'}
          </button>
        ) : undefined} />

      <div className="card">
        {loading ? <Spinner /> : notifs.length === 0 ? (
          <EmptyState icon="bi-bell-slash" title="No notifications" desc="You're all caught up! 🎉" />
        ) : (
          <>
            {notifs.map(n => {
              const meta = TYPE_ICON[n.type] || TYPE_ICON.GENERAL;
              return (
                <div key={n.id} onClick={() => !n.isRead && markRead(n.id)}
                  style={{
                    display: 'flex', alignItems: 'flex-start', gap: 14, padding: '14px 20px',
                    borderBottom: '1px solid var(--border)', cursor: !n.isRead ? 'pointer' : 'default',
                    background: !n.isRead ? 'rgba(59,130,246,0.04)' : 'transparent',
                    transition: 'background 0.15s',
                  }}
                  onMouseEnter={e => { if (!n.isRead) e.currentTarget.style.background = 'rgba(59,130,246,0.08)'; }}
                  onMouseLeave={e => { if (!n.isRead) e.currentTarget.style.background = 'rgba(59,130,246,0.04)'; }}>
                  <div style={{
                    width: 40, height: 40, borderRadius: '50%',
                    background: `${meta.color}18`, display: 'flex', alignItems: 'center', justifyContent: 'center',
                    fontSize: '1rem', color: meta.color, flexShrink: 0, marginTop: 2,
                  }}>
                    <i className={`bi ${meta.icon}`} />
                  </div>
                  <div style={{ flex: 1, overflow: 'hidden' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                      <div style={{ fontWeight: !n.isRead ? 700 : 500, fontSize: '0.9rem' }}>{n.title}</div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexShrink: 0 }}>
                        {!n.isRead && <span className="badge badge-primary" style={{ fontSize: '0.62rem' }}>NEW</span>}
                        <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', whiteSpace: 'nowrap' }}>{fmt.datetime(n.createdAt)}</span>
                      </div>
                    </div>
                    <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem', marginTop: 3, marginBottom: 0, lineHeight: 1.5 }}>{n.message}</p>
                    {n.referenceType && (
                      <span className="tag" style={{ marginTop: 4 }}>
                        <i className="bi bi-link" />{n.referenceType} #{n.referenceId}
                      </span>
                    )}
                  </div>
                </div>
              );
            })}
            {totalPages > 1 && (
              <div style={{ display: 'flex', justifyContent: 'center', padding: '16px 0', borderTop: '1px solid var(--border)' }}>
                <Pagination page={page} total={totalPages} onChange={setPage} />
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default NotificationsPage;
