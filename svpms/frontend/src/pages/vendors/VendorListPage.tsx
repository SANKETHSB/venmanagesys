import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { vendorAPI } from '../../services/api';
import { Vendor, VendorStatus } from '../../types';
import { StatusBadge, Pagination, Spinner, EmptyState, PageHeader, fmt } from '../../components/common/SharedComponents';

const VendorListPage: React.FC = () => {
  const [vendors, setVendors] = useState<Vendor[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<VendorStatus | ''>('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [total, setTotal] = useState(0);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await vendorAPI.getAll({ search: search || undefined, status: status || undefined, page, size: 10 });
      const d = res.data.data;
      setVendors(d.content); setTotalPages(d.totalPages); setTotal(d.totalElements);
    } catch { toast.error('Failed to load vendors'); }
    finally { setLoading(false); }
  }, [search, status, page]);

  useEffect(() => { load(); }, [load]);

  return (
    <div>
      <PageHeader title="Vendor Management" subtitle={`${total} vendors registered`} />

      {/* Filters */}
      <div className="filter-bar" style={{ marginBottom: 16 }}>
        <div className="search-input-wrap" style={{ flex: 1 }}>
          <i className="bi bi-search" />
          <input className="form-control" placeholder="Search by name, GST or registration ID..."
            value={search} onChange={e => { setSearch(e.target.value); setPage(0); }} />
        </div>
        <select className="form-control form-select" style={{ width: 180 }} value={status}
          onChange={e => { setStatus(e.target.value as any); setPage(0); }}>
          <option value="">All Statuses</option>
          {['PENDING_APPROVAL','APPROVED','REJECTED','SUSPENDED'].map(s =>
            <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
        </select>
        <button className="btn btn-secondary" onClick={() => { setSearch(''); setStatus(''); setPage(0); }}>
          <i className="bi bi-x-circle" /> Clear
        </button>
      </div>

      <div className="table-wrapper">
        {loading ? <Spinner /> : vendors.length === 0 ? (
          <EmptyState icon="bi-people" title="No vendors found" desc="Try adjusting your filters" />
        ) : (
          <>
            <div style={{ overflowX: 'auto' }}>
              <table className="table">
                <thead>
                  <tr>
                    <th>#</th><th>Company</th><th>GST Number</th><th>Registration ID</th>
                    <th>Email</th><th>Status</th><th>Compliance</th><th>Registered</th><th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {vendors.map((v, i) => (
                    <tr key={v.id}>
                      <td style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>{page * 10 + i + 1}</td>
                      <td>
                        <div style={{ fontWeight: 600 }}>{v.companyName}</div>
                        {v.contactPerson && <div style={{ color: 'var(--text-muted)', fontSize: '0.78rem' }}>{v.contactPerson}</div>}
                      </td>
                      <td><span className="code-text">{v.gstNumber}</span></td>
                      <td style={{ fontSize: '0.82rem' }}>{v.registrationId}</td>
                      <td style={{ fontSize: '0.82rem' }}>{v.email}</td>
                      <td><StatusBadge status={v.status} /></td>
                      <td>
                        <span className={`badge ${v.isCompliant ? 'badge-success' : 'badge-danger'}`}>
                          {v.isCompliant ? '✓ Compliant' : '✗ Non-Compliant'}
                        </span>
                      </td>
                      <td style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{fmt.date(v.registeredAt)}</td>
                      <td>
                        <Link to={`/vendors/${v.id}`} className="btn btn-outline-primary btn-sm">
                          <i className="bi bi-eye" /> View
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '12px 16px', borderTop: '1px solid var(--border)' }}>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                Showing {page * 10 + 1}–{Math.min((page + 1) * 10, total)} of {total}
              </span>
              <Pagination page={page} total={totalPages} onChange={setPage} />
            </div>
          </>
        )}
      </div>
    </div>
  );
};

export default VendorListPage;
