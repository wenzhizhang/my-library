import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import axios from 'axios';
import AdminPage from '../components/AdminPage';
import i18n from '../i18n';

jest.mock('axios');
jest.mock('recharts', () => {
  const Box = ({ children }) => <div>{children}</div>;
  return {
    ResponsiveContainer: Box,
    BarChart: Box,
    Bar: () => null,
    CartesianGrid: () => null,
    XAxis: () => null,
    YAxis: () => null,
    Tooltip: () => null,
  };
});

function renderAdmin(role = 'owner') {
  const mockAuth = {
    isAuthenticated: true,
    user: role ? { id: 1, username: 'boss', role } : null,
    token: 'fake-token',
    login: jest.fn(),
    logout: jest.fn(),
    isAdmin: role === 'owner' || role === 'admin',
    isOwner: role === 'owner',
  };
  jest.spyOn(require('../AuthContext'), 'useAuth').mockReturnValue(mockAuth);
  const { MemoryRouter } = jest.requireActual('react-router');
  return render(
    <MemoryRouter>
      <AdminPage />
    </MemoryRouter>
  );
}

const overview = {
  traffic: {
    total_visits: 12,
    today_visits: 3,
    last_7_days_visits: 8,
    unique_visitors: 5,
    unique_visitors_today: 2,
    daily: [{ date: '2026-12-27', count: 3 }],
    top_paths: [{ path: '/my-library/books', count: 7 }],
    recent: [{ ip: '1.2.3.4', path: '/my-library/books', timestamp: '2026-12-27T10:00:00' }],
  },
  library: {
    total_users: 2,
    total_admins: 1,
    total_user_books: 10,
    demo_books: 4,
    users: [],
  },
  storage: {
    data_dir: '/app/data',
    data_dir_size: 2048,
    databases: [{ name: 'demo.db', size: 1024 }],
    disk_total: 10000,
    disk_used: 5000,
    disk_free: 5000,
  },
  system: {
    uptime_seconds: 3661,
    memory_rss: 4096,
    load_average: [0.1, 0.2, 0.3],
    python_version: '3.12.0',
  },
};

const configs = [
  {
    key: 'purchase_stores',
    filename: 'purchase_stores.json',
    overridden: false,
    data: { purchase_stores: ['京东自营', '淘宝'] },
  },
  {
    key: 'book_field_options',
    filename: 'book_field_options.json',
    overridden: true,
    data: {
      binding_types: ['精装'],
      paper_types: ['胶版纸'],
      languages: ['中文'],
      compose_types: ['横排'],
    },
  },
];

beforeEach(async () => {
  jest.clearAllMocks();
  await i18n.changeLanguage('zh-CN');
  axios.get.mockImplementation((url) => {
    if (url.includes('/admin/overview')) {
      return Promise.resolve({ data: overview });
    }
    if (url.includes('/admin/config')) {
      return Promise.resolve({ data: { configs } });
    }
    if (url.includes('/admin/users')) {
      return Promise.resolve({
        data: {
          users: [
            { id: 1, username: 'boss', role: 'owner', book_count: 1, db_size: 100 },
            { id: 2, username: 'alice', role: 'user', book_count: 2, db_size: 200 },
          ],
        },
      });
    }
    return Promise.reject(new Error('unexpected url ' + url));
  });
  axios.put.mockResolvedValue({
    data: {
      key: 'purchase_stores',
      filename: 'purchase_stores.json',
      overridden: true,
      data: { purchase_stores: ['甲店'] },
    },
  });
  axios.post.mockResolvedValue({
    data: {
      key: 'purchase_stores',
      filename: 'purchase_stores.json',
      overridden: false,
      data: { purchase_stores: ['京东自营', '淘宝'] },
    },
  });
});

afterEach(() => {
  jest.restoreAllMocks();
});

test('non-admin users see a forbidden message and no admin requests', () => {
  renderAdmin('user');
  expect(screen.getByText('仅站长与管理员可以访问此页面。')).toBeInTheDocument();
  expect(axios.get).not.toHaveBeenCalled();
});

test('owner sees traffic, library, storage and system monitoring data', async () => {
  renderAdmin('owner');
  await waitFor(() => {
    expect(screen.getByText('总访问量')).toBeInTheDocument();
  });
  expect(screen.getByText('12')).toBeInTheDocument();
  expect(screen.getAllByText('/my-library/books').length).toBeGreaterThan(0);
  expect(screen.queryByText('注册用户')).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole('tab', { name: '图库数据' }));
  await waitFor(() => {
    expect(screen.getByText('注册用户')).toBeInTheDocument();
  });
  expect(screen.getByText('1.0 KB')).toBeInTheDocument();
  expect(screen.getByText('3.12.0')).toBeInTheDocument();
});

test('monitoring has three left-side tabs and separates recent visits', async () => {
  renderAdmin('owner');
  await waitFor(() => expect(screen.getByText('总访问量')).toBeInTheDocument());

  const monitorNav = screen.getByRole('tablist', { name: '数据监测' });
  expect(monitorNav).toHaveClass('admin-config-nav');
  expect(
    screen.getAllByRole('tab').filter((tab) => monitorNav.contains(tab))
  ).toHaveLength(3);
  expect(screen.getByRole('tab', { name: '访问数据' })).toHaveAttribute(
    'aria-selected',
    'true'
  );

  fireEvent.click(screen.getByRole('tab', { name: '最近访问' }));
  await waitFor(() => expect(screen.getByText('1.2.3.4')).toBeInTheDocument());
  expect(screen.getByText('2026-12-27 10:00:00')).toBeInTheDocument();
  expect(screen.queryByText('总访问量')).not.toBeInTheDocument();
});

test('owner can edit and save a config list', async () => {
  renderAdmin('owner');
  await waitFor(() => expect(screen.getByText('数据监测')).toBeInTheDocument());

  fireEvent.click(screen.getByText('服务配置'));
  await waitFor(() => expect(screen.getAllByText('购买渠道').length).toBeGreaterThan(0));

  const inputs = screen.getAllByDisplayValue('京东自营');
  fireEvent.change(inputs[0], { target: { value: '甲店' } });
  fireEvent.click(screen.getByText('保存'));

  await waitFor(() => {
    expect(axios.put).toHaveBeenCalledWith(
      expect.stringContaining('/admin/config/purchase_stores'),
      { purchase_stores: ['甲店', '淘宝'] }
    );
  });
  await waitFor(() => {
    expect(screen.getByText('配置已保存并立即生效。')).toBeInTheDocument();
  });
});

test('reset is disabled for default config and calls reset for customized config', async () => {
  renderAdmin('owner');
  await waitFor(() => expect(screen.getByText('数据监测')).toBeInTheDocument());
  fireEvent.click(screen.getByText('服务配置'));
  await waitFor(() => expect(screen.getByText('恢复默认')).toBeInTheDocument());
  expect(screen.getByText('恢复默认').closest('button')).toBeDisabled();

  fireEvent.click(screen.getByText('图书字段选项'));
  await waitFor(() => expect(screen.getByText('装帧类型')).toBeInTheDocument());
  expect(screen.getByText('恢复默认').closest('button')).not.toBeDisabled();

  fireEvent.click(screen.getByText('恢复默认'));
  await waitFor(() => {
    expect(axios.post).toHaveBeenCalledWith(
      expect.stringContaining('/admin/config/book_field_options/reset')
    );
  });
});

test('owner sees users tab and can promote a user to admin', async () => {
  renderAdmin('owner');
  await waitFor(() => expect(screen.getByText('用户权限')).toBeInTheDocument());
  fireEvent.click(screen.getByText('用户权限'));
  await waitFor(() => expect(screen.getByText('alice')).toBeInTheDocument());

  const select = screen.getByDisplayValue('普通用户');
  fireEvent.change(select, { target: { value: 'admin' } });
  await waitFor(() => {
    expect(axios.put).toHaveBeenCalledWith(
      expect.stringContaining('/admin/users/2/role'),
      { role: 'admin' }
    );
  });
});

test('admin does not see the role-management tab', async () => {
  renderAdmin('admin');
  await waitFor(() => expect(screen.getByText('数据监测')).toBeInTheDocument());
  expect(screen.queryByText('用户权限')).not.toBeInTheDocument();
});
