import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Chart as ChartJS, ArcElement, Tooltip, Legend, CategoryScale, LinearScale, BarElement, Title } from 'chart.js';
import { Doughnut, Bar } from 'react-chartjs-2';
import { dashboardAPI } from '../../services/api';
import { DashboardStats } from '../../types';
import { useAuth } from '../../context/AuthContext';
import { PageHeader, Spinner, fmt } from '../../components/common/SharedComponents';

ChartJS.register(ArcElement, Tooltip, Legend, CategoryScale, LinearScale, BarElement, Title);

const StatCard: React.FC<{ label: string; value: number | string; icon: string; color: string; to?: string; sub?: string }> =
  ({ label, value, icon, color, to, sub }) => {
    const card = (
      <div className="card stat-card" style={{ height: '100%' }}>
        <div className="card-body" style={{ padding: 20 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <div>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.8rem', fontWeight: 500, marginBottom: 6 }}>{label}</p>
              <h3 style={{ fontWeight: 800, fontSize: '1.8rem', color: 'var(--text)', marginBottom: 2 }}>{value}</h3>
              {sub && <p style={{ color: 'var(--text-muted)', fontSize: '0.75rem' }}>{sub}</p>}
            </div>
            <div className="stat-icon" style={{ background: `${color}20`, color }}>
              <i className={`bi ${icon}`} />
            </div>
          </div>
        </div>
      </div>
    );
    return to ? <Link to={to} style={{ textDecoration: 'none', display: 'block', height: '100%' }}>{card}</Link> : card;
  };

const DashboardPage: React.FC = () => {
  const { isAdmin, isManager, isCompliance, isVendor } = useAuth();
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isVendor) {
      dashboardAPI.getKpis()
        .then(r => setStats(r.data.data))
        .catch(() => { })
        .finally(() => setLoading(false));
    } else setLoading(false);
  }, [isVendor]);

  if (loading) return <Spinner msg="Loading dashboard..." />;

  if (isVendor) return (
    <div>
      <PageHeader title="Vendor Dashboard" subtitle="Welcome to your procurement portal" />
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 16 }}>
        <StatCard label="My RFQs" value="View All" icon="bi-file-earmark-text-fill" color="#3b82f6" to="/rfqs" />
        <StatCard label="My Quotations" value="View All" icon="bi-receipt" color="#22c55e" to="/quotations" />
        <StatCard label="Purchase Orders" value="View All" icon="bi-bag-check-fill" color="#06b6d4" to="/purchase-orders" />
        <StatCard label="Notifications" value="Check" icon="bi-bell-fill" color="#f59e0b" to="/notifications" />
      </div>
    </div>
  );

  if (!stats) return <div className="empty-state"><i className="bi bi-exclamation-triangle" /><h6>Unable to load dashboard</h6></div>;

  const doughnutData = {
    labels: stats.vendorsByStatus?.map(v => v.status.replace('_', ' ')) || [],
    datasets: [{
      data: stats.vendorsByStatus?.map(v => v.count) || [],
      backgroundColor: ['#f59e0b', '#22c55e', '#ef4444', '#6b7280'],
      borderWidth: 0, hoverOffset: 6,
    }],
  };

  const barData = {
    labels: stats.rfqTrend?.map(r => r.status) || [],
    datasets: [{
      label: 'RFQs',
      data: stats.rfqTrend?.map(r => r.count) || [],
      backgroundColor: ['#3b82f6', '#6b7280', '#22c55e', '#a855f7'],
      borderRadius: 8, borderSkipped: false,
    }],
  };

  return (
    <div>
      <PageHeader title="Dashboard" subtitle="Procurement KPIs at a glance" />

      {/* KPI Cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 14, marginBottom: 24 }}>
        <StatCard label="Total Vendors" value={stats.totalVendors} icon="bi-people-fill" color="#3b82f6" to="/vendors" sub={`${stats.approvedVendors} approved`} />
        <StatCard label="Pending Approval" value={stats.pendingVendors} icon="bi-hourglass-split" color="#f59e0b" to="/vendors?status=PENDING_APPROVAL" />
        <StatCard label="Open RFQs" value={stats.openRfqs} icon="bi-file-earmark-text-fill" color="#22c55e" to="/rfqs?status=OPEN" />
        <StatCard label="Awarded RFQs" value={stats.awardedRfqs} icon="bi-trophy-fill" color="#a855f7" to="/rfqs?status=AWARDED" />
        <StatCard label="Total Quotations" value={stats.totalQuotations} icon="bi-receipt" color="#06b6d4" to="/quotations" />
        <StatCard label="Purchase Orders" value={stats.totalPOs} icon="bi-bag-check-fill" color="#10b981" to="/purchase-orders" />
        {(isAdmin || isCompliance) && (
          <StatCard label="Expiring Docs" value={stats.expiringDocuments} icon="bi-exclamation-triangle-fill" color="#ef4444" sub={`${stats.expiredDocuments} expired`} />
        )}
      </div>

      {/* Charts */}
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.5fr', gap: 16, marginBottom: 24 }}>
        <div className="card">
          <div className="card-header">Vendor Status Distribution</div>
          <div className="card-body" style={{ height: 260, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Doughnut data={doughnutData} options={{ cutout: '65%', plugins: { legend: { position: 'bottom' } }, maintainAspectRatio: false }} />
          </div>
        </div>
        <div className="card">
          <div className="card-header">RFQ Status Overview</div>
          <div className="card-body" style={{ height: 260 }}>
            <Bar data={barData} options={{
              responsive: true, maintainAspectRatio: false,
              plugins: { legend: { display: false } },
              scales: { y: { beginAtZero: true, grid: { color: 'var(--border)' } }, x: { grid: { display: false } } },
            }} />
          </div>
        </div>
      </div>

      {/* Top Vendors + Quick Actions */}
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
        {stats.topVendors && stats.topVendors.length > 0 && (
          <div className="card">
            <div className="card-header">Top Performing Vendors</div>
            <div style={{ padding: '0 0 8px' }}>
              {stats.topVendors.map((v, i) => (
                <div key={i} style={{ display: 'flex', alignItems: 'center', padding: '10px 20px', borderBottom: '1px solid var(--border)', gap: 12 }}>
                  <div style={{ width: 28, height: 28, borderRadius: '50%', background: '#3b82f620', color: '#3b82f6', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '0.8rem', fontWeight: 700 }}>
                    {i + 1}
                  </div>
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 600, fontSize: '0.875rem' }}>{v.name}</div>
                    <div style={{ color: 'var(--text-muted)', fontSize: '0.75rem' }}>{v.won} RFQs won</div>
                  </div>
                  <div style={{ fontSize: '0.8rem', fontWeight: 600, color: '#22c55e' }}>★ {v.score.toFixed(1)}</div>
                </div>
              ))}
            </div>
          </div>
        )}

        <div className="card">
          <div className="card-header">Quick Actions</div>
          <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {(isAdmin || isManager) && (
              <Link to="/vendors?status=PENDING_APPROVAL" className="btn btn-warning" style={{ justifyContent: 'flex-start' }}>
                <i className="bi bi-person-check" /> Review Pending Vendors ({stats.pendingVendors})
              </Link>
            )}
            {isManager && (
              <Link to="/rfqs/create" className="btn btn-primary" style={{ justifyContent: 'flex-start' }}>
                <i className="bi bi-plus-circle" /> Create New RFQ
              </Link>
            )}
            <Link to="/rfqs?status=CLOSED" className="btn btn-secondary" style={{ justifyContent: 'flex-start' }}>
              <i className="bi bi-file-earmark-check" /> View Closed RFQs ({stats.closedRfqs})
            </Link>
            <Link to="/purchase-orders" className="btn btn-info" style={{ justifyContent: 'flex-start' }}>
              <i className="bi bi-bag" /> View All Purchase Orders ({stats.totalPOs})
            </Link>
            {(isAdmin || isCompliance) && (
              <Link to="/audit-logs" className="btn btn-secondary" style={{ justifyContent: 'flex-start' }}>
                <i className="bi bi-shield-check" /> View Audit Logs
              </Link>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export default DashboardPage;
