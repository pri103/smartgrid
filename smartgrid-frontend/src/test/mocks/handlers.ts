import { http, HttpResponse } from 'msw';

export const MOCK_USER_TOKEN =
  'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJzdHVkZW50X3VzZXIiLCJ1c2VySWQiOjcsInJvbGUiOiJVU0VSIiwiZXhwIjo5OTk5OTk5OTk5fQ.dummy_user_signature';

export const MOCK_ADMIN_TOKEN =
  'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJmYWN1bHR5X2FkbWluIiwidXNlcklkIjoxLCJyb2xlIjoiQURNSU4iLCJleHAiOjk5OTk5OTk5OTl9.dummy_admin_signature';

export const MOCK_EXPIRED_TOKEN =
  'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJleHBpcmVkX3VzZXIiLCJ1c2VySWQiOjIsInJvbGUiOiJVU0VSIiwiZXhwIjoxMDAwMDAwMDAwfQ.dummy_expired_signature';

export const mockUsers = [
  { id: 1, username: 'faculty_admin', email: 'faculty@gridpulse.edu', role: 'ADMIN', createdAt: new Date().toISOString() },
  { id: 7, username: 'student_user', email: 'student@gridpulse.edu', role: 'USER', createdAt: new Date().toISOString() },
  { id: 14, username: 'priya', email: 'priya@gridpulse.edu', role: 'USER', createdAt: new Date().toISOString() },
  { id: 15, username: 'rahul', email: 'rahul@gridpulse.edu', role: 'USER', createdAt: new Date().toISOString() },
  { id: 16, username: 'apex', email: 'apex@gridpulse.edu', role: 'USER', createdAt: new Date().toISOString() },
];

export const mockMeters = [
  {
    meterId: 1,
    meterNumber: 'M001',
    location: 'HQ Substation Alpha',
    owner: 'GridPulse Operations',
    status: 'ACTIVE',
    threshold: 20.0,
    userId: 14,
  },
  {
    meterId: 2,
    meterNumber: 'M002',
    location: 'Industrial Zone Plot 12',
    owner: 'Apex Manufacturing',
    status: 'ACTIVE',
    threshold: 50.0,
    userId: 16,
  },
  {
    meterId: 3,
    meterNumber: 'M003',
    location: 'Downtown Substation 9',
    owner: 'rahul',
    status: 'INACTIVE',
    threshold: 45.0,
    userId: 15,
  },
];

export const mockAlerts = [
  {
    id: 1,
    meterId: 1,
    threshold: 20.0,
    actualConsumption: 28.5,
    message: 'Anomaly detected: consumption 28.50 kWh exceeded threshold 20.00 kWh',
    status: 'OPEN',
    createdAt: new Date().toISOString(),
  },
  {
    id: 2,
    meterId: 2,
    threshold: 50.0,
    actualConsumption: 65.2,
    message: 'Critical Overload: Meter M002 exceeded safety threshold',
    status: 'ACKNOWLEDGED',
    createdAt: new Date(Date.now() - 3600000).toISOString(),
  },
  {
    id: 3,
    meterId: 1,
    threshold: 20.0,
    actualConsumption: 22.8,
    message: 'Previous anomaly resolved by dispatch',
    status: 'RESOLVED',
    createdAt: new Date(Date.now() - 7200000).toISOString(),
  },
];

const API = 'http://localhost:8000';

export const handlers = [
  // Auth: Login
  http.post(`${API}/auth/login`, async ({ request }) => {
    const body = (await request.json()) as any;
    if (body.username === 'student_user' && body.password === 'password123') {
      return HttpResponse.json({
        token: MOCK_USER_TOKEN,
        type: 'Bearer',
        username: 'student_user',
        email: 'student@gridpulse.edu',
        role: 'USER',
        message: 'Login successful',
      });
    }
    if (body.username === 'faculty_admin' && body.password === 'admin123') {
      return HttpResponse.json({
        token: MOCK_ADMIN_TOKEN,
        type: 'Bearer',
        username: 'faculty_admin',
        email: 'faculty@gridpulse.edu',
        role: 'ADMIN',
        message: 'Login successful',
      });
    }
    return HttpResponse.json(
      { error: 'Invalid username or password' },
      { status: 401 }
    );
  }),

  // Auth: Register
  http.post(`${API}/auth/register`, async ({ request }) => {
    const body = (await request.json()) as any;
    if (body.username === 'existing_user') {
      return HttpResponse.json(
        { error: 'Username is already taken' },
        { status: 400 }
      );
    }
    return HttpResponse.json(
      {
        token: body.role === 'ADMIN' ? MOCK_ADMIN_TOKEN : MOCK_USER_TOKEN,
        type: 'Bearer',
        username: body.username,
        email: body.email,
        role: body.role || 'USER',
        message: 'User registered successfully',
      },
      { status: 201 }
    );
  }),

  // Meters: Get all
  http.get(`${API}/meters`, () => {
    return HttpResponse.json(mockMeters);
  }),

  // Meters: Get by ID
  http.get(`${API}/meters/:id`, ({ params }) => {
    const id = parseInt(params.id as string, 10);
    const m = mockMeters.find((item) => item.meterId === id);
    if (!m) {
      return HttpResponse.json({ error: `Meter not found with id: ${id}`, status: 404 }, { status: 404 });
    }
    return HttpResponse.json(m);
  }),

  // Meters: Register
  http.post(`${API}/meters`, async ({ request }) => {
    const body = (await request.json()) as any;
    const newMeter = {
      meterId: mockMeters.length + 1,
      ...body,
      threshold: body.threshold || 50.0,
      status: body.status || 'ACTIVE',
    };
    return HttpResponse.json(newMeter, { status: 201 });
  }),

  // Meters: Delete
  http.delete(`${API}/meters/:id`, ({ params }) => {
    return HttpResponse.json({ message: `Meter deleted successfully` });
  }),

  // Meters: Readings
  http.get(`${API}/meters/:id/readings`, () => {
    return HttpResponse.json([
      { id: 1, meterId: 1, timestamp: new Date().toISOString(), consumption: 15.4 },
      { id: 2, meterId: 1, timestamp: new Date(Date.now() - 3600000).toISOString(), consumption: 22.8 },
    ]);
  }),

  // Usage: Dashboard
  http.get(`${API}/usage/dashboard`, () => {
    return HttpResponse.json({
      totalMeters: 3,
      activeMeters: 2,
      inactiveMeters: 1,
      totalReadings: 24,
      todayConsumption: 84.5,
      totalConsumption: 320.1,
      activeAlertsCount: 1,
      recentAlerts: mockAlerts,
      recentReadings: [
        { id: 1, meterId: 1, timestamp: new Date().toISOString(), consumption: 15.4 },
        { id: 2, meterId: 2, timestamp: new Date().toISOString(), consumption: 28.5 },
      ],
    });
  }),

  // Usage: Post Reading
  http.post(`${API}/usage`, async ({ request }) => {
    const body = (await request.json()) as any;
    if (body.meterId === 999) {
      return HttpResponse.json({ error: 'Meter not found with id: 999', status: 404 }, { status: 404 });
    }
    return HttpResponse.json({
      id: 101,
      meterId: body.meterId,
      timestamp: body.timestamp || new Date().toISOString(),
      consumption: body.consumption,
    }, { status: 201 });
  }),

  // Alerts: Get all
  http.get(`${API}/alerts`, () => {
    return HttpResponse.json(mockAlerts);
  }),

  // Alerts: Get by meter
  http.get(`${API}/alerts/meter/:meterId`, ({ params }) => {
    const mId = parseInt(params.meterId as string, 10);
    return HttpResponse.json(mockAlerts.filter((a) => a.meterId === mId));
  }),

  // Alerts: Acknowledge
  http.put(`${API}/alerts/:id/acknowledge`, ({ params }) => {
    const id = parseInt(params.id as string, 10);
    const alert = mockAlerts.find((a) => a.id === id);
    return HttpResponse.json({ ...(alert || {}), status: 'ACKNOWLEDGED' });
  }),

  // Alerts: Resolve
  http.put(`${API}/alerts/:id/resolve`, async ({ params, request }) => {
    const id = parseInt(params.id as string, 10);
    const body = (await request.json().catch(() => ({}))) as any;
    const alert = mockAlerts.find((a) => a.id === id);
    return HttpResponse.json({
      ...(alert || {}),
      status: 'RESOLVED',
      resolutionNotes: body?.resolutionNotes || 'Resolved by admin',
      resolvedAt: new Date().toISOString(),
    });
  }),

  // Users: Get all
  http.get(`${API}/auth/users`, () => {
    return HttpResponse.json(mockUsers);
  }),

  // Users: Get by ID
  http.get(`${API}/auth/users/:id`, ({ params }) => {
    const id = parseInt(params.id as string, 10);
    const u = mockUsers.find((item) => item.id === id);
    if (!u) return HttpResponse.json({ error: 'User not found' }, { status: 404 });
    return HttpResponse.json(u);
  }),

  // Users: Update role
  http.put(`${API}/auth/users/:id/role`, async ({ params, request }) => {
    const id = parseInt(params.id as string, 10);
    const body = (await request.json()) as any;
    const u = mockUsers.find((item) => item.id === id);
    return HttpResponse.json({ ...(u || {}), role: body.role });
  }),

  // Users: Delete
  http.delete(`${API}/auth/users/:id`, () => {
    return HttpResponse.json({ message: 'User deleted successfully' });
  }),

  // Meters: Assign Single
  http.put(`${API}/meters/:id/assign`, async ({ params, request }) => {
    const id = parseInt(params.id as string, 10);
    const body = (await request.json()) as any;
    const m = mockMeters.find((item) => item.meterId === id);
    return HttpResponse.json({ ...(m || {}), userId: body.userId });
  }),

  // Meters: Assign Batch
  http.post(`${API}/meters/assign-batch`, async ({ request }) => {
    return HttpResponse.json({ message: 'Meters successfully assigned to user' });
  }),

  // Meters: Update Status
  http.patch(`${API}/meters/:id/status`, async ({ params, request }) => {
    const id = parseInt(params.id as string, 10);
    const body = (await request.json()) as any;
    const m = mockMeters.find((item) => item.meterId === id);
    return HttpResponse.json({ ...(m || {}), status: body.status });
  }),
];
