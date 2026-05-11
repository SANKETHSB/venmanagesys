import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { rfqAPI } from '../../services/api';
import { RFQ, RFQStatus } from '../../types';
import { StatusBadge, Pagination, Spinner, EmptyState, PageHeader, fmt } from '../../components/common/SharedComponents';
import { useAuth } from '../../context/AuthContext';

const RfqListPage: React.FC = () => {
  const { isManager, isVendor, user } = useAuth();
  const [rfqs, setRfqs] = useState<RFQ[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<RFQStatus | ''>('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [total, setTotal] = useState(0);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = isVendor
        ? await rfqAPI.getForVendor(user!.id, { page, size: 10 })
        : await rfqAPI.getAll({ search: search || undefined, status: status || undefined, page, size: 10 });
      const d = res.data.data;
      setRfqs(d.content); setTotalPages(d.totalPages); setTotal(d.totalElements);
    } catch { toast.error('Failed to load RFQs'); }
    finally { setLoading(false); }
  }, [search, status, page, isVendor, user]);

  useEffect(() => { load(); }, [load]);

  const deadlinePast = (d: string) => new Date(d) < new Date();

  return (
    <div>
      <PageHeader title="Request for Quotations" subtitle={`${total} RFQs`}
        actions={isManager ? <Link to="/rfqs/create" className="btn btn-primary"><i className="bi bi-plus-circle" /> Create RFQ</Link> : undefined} />

      {!isVendor && (
        <div className="filter-bar">
          <div className="search-input-wrap" style={{ flex: 1 }}>
            <i className="bi bi-search" />
            <input className="form-control" placeholder="Search by title or RFQ number..."
              value={search} onChange={e => { setSearch(e.target.value); setPage(0); }} />
          </div>
          <select className="form-control form-select" style={{ width: 160 }} value={status}
            onChange={e => { setStatus(e.target.value as any); setPage(0); }}>
            <option value="">All Statuses</option>
            {['OPEN','CLOSED','AWARDED','ARCHIVED'].map(s => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
      )}

      <div className="table-wrapper">
        {loading ? <Spinner /> : rfqs.length === 0 ? (
          <EmptyState icon="bi-file-earmark-text" title="No RFQs found"
            desc={isVendor ? "You haven't been invited to any RFQs yet" : "Create your first RFQ"}
            action={isManager ? <Link to="/rfqs/create" className="btn btn-primary btn-sm">Create RFQ</Link> : undefined} />
        ) : (
          <>
            <div style={{ overflowX: 'auto' }}>
              <table className="table">
                <thead>
                  <tr><th>RFQ Number</th><th>Title</th><th>Items</th><th>Deadline</th><th>Status</th><th>Quotations</th><th>Created By</th><th>Actions</th></tr>
                </thead>
                <tbody>
                  {rfqs.map(r => (
                    <tr key={r.id}>
                      <td><span className="code-text">{r.rfqNumber}</span></td>
                      <td>
                        <div style={{ fontWeight: 600 }}>{r.title}</div>
                        {r.awardedVendorName && <div style={{ color: '#22c55e', fontSize: '0.75rem' }}>🏆 {r.awardedVendorName}</div>}
                      </td>
                      <td><span className="badge badge-secondary">{r.items?.length || 0}</span></td>
                      <td>
                        <div style={{ fontSize: '0.82rem', color: deadlinePast(r.deadline) && r.status === 'OPEN' ? '#ef4444' : 'var(--text)' }}>
                          {deadlinePast(r.deadline) && r.status === 'OPEN' && <i className="bi bi-exclamation-triangle" style={{ marginRight: 4 }} />}
                          {fmt.datetime(r.deadline)}
                        </div>
                      </td>
                      <td><StatusBadge status={r.status} /></td>
                      <td><span className="badge badge-info">{r.quotationCount || 0}</span></td>
                      <td style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>{r.createdByName}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Link to={`/rfqs/${r.id}`} className="btn btn-outline-primary btn-sm"><i className="bi bi-eye" /></Link>
                          {isVendor && r.status === 'OPEN' && !deadlinePast(r.deadline) && (
                            <Link to={`/quotations/submit/${r.id}`} className="btn btn-success btn-sm">Quote</Link>
                          )}
                          {isManager && r.status === 'AWARDED' && (
                            <Link to={`/purchase-orders/create/${r.id}`} className="btn btn-primary btn-sm">PO</Link>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '12px 16px', borderTop: '1px solid var(--border)' }}>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Showing {page * 10 + 1}–{Math.min((page + 1) * 10, total)} of {total}</span>
              <Pagination page={page} total={totalPages} onChange={setPage} />
            </div>
          </>
        )}
      </div>
    </div>
  );
};

export default RfqListPage;
