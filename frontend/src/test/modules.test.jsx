import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import Pagination from '../components/ui/Pagination';
import TicketsPage from '../pages/user/TicketsPage';
import ServicesPage from '../pages/user/ServicesPage';
import AdminUsersPage from '../pages/admin/AdminUsersPage';
import AdminContentPage from '../pages/admin/AdminContentPage';
import AdminDialogflowPage from '../pages/admin/AdminDialogflowPage';

vi.mock('../services/ticketApi', () => ({
  ticketApi: {
    list: vi.fn(),
    create: vi.fn(),
    get: vi.fn(),
    replies: vi.fn(),
    reply: vi.fn(),
  },
  adminTicketApi: {},
}));

vi.mock('../services/authApi', () => ({
  healthApi: { get: vi.fn() },
  authApi: {},
  userApi: {},
}));

vi.mock('../services/catalogueApi', () => ({
  catalogueApi: {
    categories: vi.fn(),
    services: vi.fn(),
    featured: vi.fn(),
    byCategory: vi.fn(),
    bySlug: vi.fn(),
    serviceFaqs: vi.fn(),
    faqs: vi.fn(),
  },
  adminCatalogueApi: {
    categories: vi.fn(),
    createCategory: vi.fn(),
    updateCategory: vi.fn(),
    deleteCategory: vi.fn(),
    services: vi.fn(),
    createService: vi.fn(),
    updateService: vi.fn(),
    publishService: vi.fn(),
    deleteService: vi.fn(),
    faqs: vi.fn(),
    createFaq: vi.fn(),
    updateFaq: vi.fn(),
    publishFaq: vi.fn(),
    deleteFaq: vi.fn(),
  },
  adminAnnouncementApi: {
    list: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    publish: vi.fn(),
    remove: vi.fn(),
  },
}));

vi.mock('../services/adminApi', () => ({
  adminUserApi: {
    search: vi.fn(),
    get: vi.fn(),
    setActive: vi.fn(),
    assignRole: vi.fn(),
    removeRole: vi.fn(),
    roles: vi.fn(),
  },
  adminDialogflowApi: {
    status: vi.fn(),
    intents: vi.fn(),
    entities: vi.fn(),
    settings: vi.fn(),
    updateSettings: vi.fn(),
    testWebhook: vi.fn(),
  },
  adminAnalyticsApi: {},
  notificationApi: { list: vi.fn(), unreadCount: vi.fn() },
}));

import { ticketApi } from '../services/ticketApi';
import { healthApi } from '../services/authApi';
import { catalogueApi, adminCatalogueApi, adminAnnouncementApi } from '../services/catalogueApi';
import { adminUserApi, adminDialogflowApi } from '../services/adminApi';

function renderPage(ui) {
  return render(<MemoryRouter>{ui}</MemoryRouter>);
}

describe('Pagination', () => {
  it('renders nothing when there is only one page', () => {
    const { container } = render(
      <Pagination page={0} totalPages={1} totalElements={3} onChange={() => {}} />
    );
    expect(container).toBeEmptyDOMElement();
  });

  it('disables Previous on the first page and calls onChange for Next', async () => {
    const onChange = vi.fn();
    render(<Pagination page={0} totalPages={3} totalElements={25} onChange={onChange} />);
    expect(screen.getByText(/Page 1 of 3/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Previous/ })).toBeDisabled();
    await userEvent.click(screen.getByRole('button', { name: /Next/ }));
    expect(onChange).toHaveBeenCalledWith(1);
  });

  it('disables Next on the last page', () => {
    render(<Pagination page={2} totalPages={3} totalElements={25} onChange={() => {}} />);
    expect(screen.getByRole('button', { name: /Next/ })).toBeDisabled();
  });
});

describe('TicketsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('shows the empty state when the user has no tickets', async () => {
    ticketApi.list.mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });
    renderPage(<TicketsPage />);
    expect(await screen.findByText('No tickets yet')).toBeInTheDocument();
  });

  it('validates the create form before calling the API', async () => {
    ticketApi.list.mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });
    renderPage(<TicketsPage />);
    await screen.findByText('No tickets yet');

    await userEvent.click(screen.getAllByRole('button', { name: /New ticket/ })[0]);
    await userEvent.click(screen.getByRole('button', { name: /Submit ticket/ }));

    expect(await screen.findByText('Subject is required')).toBeInTheDocument();
    expect(screen.getByText('Description is required')).toBeInTheDocument();
    expect(ticketApi.create).not.toHaveBeenCalled();
  });

  it('submits a valid ticket and opens its detail view', async () => {
    ticketApi.list.mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });
    ticketApi.create.mockResolvedValue({
      ticketId: 7,
      ticketNumber: 'TKT-20261223-ABC123',
      subject: 'Cannot log in',
      description: 'Password reset fails',
      status: 'OPEN',
      priority: 'MEDIUM',
      userId: 1,
      createdAt: '2026-12-23T10:00:00',
    });
    ticketApi.get.mockResolvedValue({
      ticketId: 7,
      ticketNumber: 'TKT-20261223-ABC123',
      subject: 'Cannot log in',
      description: 'Password reset fails',
      status: 'OPEN',
      priority: 'MEDIUM',
      userId: 1,
      createdAt: '2026-12-23T10:00:00',
    });
    ticketApi.replies.mockResolvedValue([]);

    renderPage(<TicketsPage />);
    await screen.findByText('No tickets yet');

    await userEvent.click(screen.getAllByRole('button', { name: /New ticket/ })[0]);
    await userEvent.type(screen.getByLabelText('Subject'), 'Cannot log in');
    await userEvent.type(screen.getByLabelText('Description'), 'Password reset fails');
    await userEvent.type(screen.getByLabelText('Category'), 'Account');
    await userEvent.click(screen.getByRole('button', { name: /Submit ticket/ }));

    await waitFor(() =>
      expect(ticketApi.create).toHaveBeenCalledWith({
        subject: 'Cannot log in',
        description: 'Password reset fails',
        category: 'Account',
        priority: 'MEDIUM',
      })
    );
    expect(await screen.findByText('TKT-20261223-ABC123')).toBeInTheDocument();
  });
});

describe('catalogue module (U3)', () => {
  beforeEach(() => {
    catalogueApi.categories.mockResolvedValue([
      { categoryId: 1, name: 'Identity', slug: 'identity' },
    ]);
    catalogueApi.featured.mockResolvedValue([]);
    catalogueApi.services.mockResolvedValue({
      content: [
        {
          serviceId: 11,
          name: 'Passport renewal',
          slug: 'passport-renewal',
          shortDesc: 'Renew a passport',
          categoryId: 1,
          categoryName: 'Identity',
          availability: 'AVAILABLE',
        },
      ],
      page: 0,
      size: 12,
      totalElements: 1,
      totalPages: 1,
    });
    catalogueApi.serviceFaqs.mockResolvedValue([
      { faqId: 1, question: 'How long does it take?', answer: 'Ten working days.' },
    ]);
  });

  it('lists real services from the catalogue API and opens their FAQs', async () => {
    renderPage(<ServicesPage />);
    expect(await screen.findByText('Passport renewal')).toBeInTheDocument();
    await userEvent.click(screen.getByText('Passport renewal'));
    expect(await screen.findByText('How long does it take?')).toBeInTheDocument();
  });

  it('shows an empty state when the catalogue has no services', async () => {
    catalogueApi.services.mockResolvedValue({
      content: [], page: 0, size: 12, totalElements: 0, totalPages: 0,
    });
    renderPage(<ServicesPage />);
    expect(await screen.findByText('No services found')).toBeInTheDocument();
  });
});

describe('admin user management (A2)', () => {
  beforeEach(() => {
    adminUserApi.search.mockResolvedValue({
      content: [
        { userId: 5, fullName: 'Demo User', email: 'demo@lumi.local', active: true, roles: ['USER'] },
      ],
      page: 0, size: 15, totalElements: 1, totalPages: 1,
    });
    adminUserApi.setActive.mockResolvedValue({});
  });

  it('lists users from the API and toggles account status', async () => {
    renderPage(<AdminUsersPage />);
    expect(await screen.findByText('Demo User')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Deactivate/ }));
    await waitFor(() => expect(adminUserApi.setActive).toHaveBeenCalledWith(5, false));
  });
});

describe('admin content management (A3)', () => {
  beforeEach(() => {
    adminCatalogueApi.categories.mockResolvedValue([
      { categoryId: 1, name: 'Identity', slug: 'identity', displayOrder: 0, active: true },
    ]);
    adminCatalogueApi.services.mockResolvedValue([]);
    adminCatalogueApi.faqs.mockResolvedValue([]);
    adminAnnouncementApi.list.mockResolvedValue([]);
  });

  it('loads categories from the admin catalogue API', async () => {
    renderPage(<AdminContentPage />);
    expect(await screen.findByText('Identity')).toBeInTheDocument();
  });
});

describe('admin dialogflow management (A4)', () => {
  beforeEach(() => {
    adminDialogflowApi.status.mockResolvedValue({
      configured: false,
      connectionStatus: 'NOT_CONFIGURED',
      webhookSecretConfigured: false,
      intentCount: 1,
      entityCount: 0,
      localOnlyIntents: 1,
      localOnlyEntities: 0,
    });
    adminDialogflowApi.settings.mockResolvedValue({
      languageCode: 'en', webhookEnabled: false, escalationEnabled: true, contextLifespan: 5,
    });
    adminDialogflowApi.intents.mockResolvedValue({
      items: [{ intentId: 1, displayName: 'support', syncStatus: 'LOCAL_ONLY', fallback: false }],
    });
    adminDialogflowApi.entities.mockResolvedValue({ items: [] });
    adminDialogflowApi.testWebhook.mockResolvedValue({
      fulfillmentText: 'I can create a support ticket so a human agent can help you.',
    });
  });

  it('shows real connection status and runs the local webhook handler test', async () => {
    renderPage(<AdminDialogflowPage />);
    expect(await screen.findByText('Not configured')).toBeInTheDocument();
    expect(screen.getByText('Local intents')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Run test/ }));
    expect(await screen.findByText(/I can create a support ticket/)).toBeInTheDocument();
  });
});