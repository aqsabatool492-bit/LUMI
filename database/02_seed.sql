-- ============================================================================
-- LUMI — Seed Data (Phase 1)
-- ----------------------------------------------------------------------------
-- Demo credentials (LOCAL DEVELOPMENT ONLY):
--   Admin : admin@lumi.local  /  Lumi@12345
--   User  : demo@lumi.local   /  Lumi@12345
-- The password_hash below is a BCrypt hash (cost 10) of "Lumi@12345".
-- CHANGE THESE PASSWORDS before any real deployment.
-- ============================================================================

-- 0. Re-run guard --------------------------------------------------------
-- This script is NOT idempotent: it inserts fixed rows with UNIQUE keys.
-- Running it twice would fail with ORA-00001. The block below stops early
-- with a clear message instead of a half-applied seed.
DECLARE
  v_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_count FROM roles;
  IF v_count > 0 THEN
    RAISE_APPLICATION_ERROR(-20010,
      'LUMI seed already applied (roles table is not empty). Re-run 01_schema.sql first to reset the development schema.');
  END IF;
END;
/

-- 1. Roles ---------------------------------------------------------------
INSERT INTO roles (role_name, description) VALUES ('USER',  'Standard application user');
INSERT INTO roles (role_name, description) VALUES ('ADMIN', 'Administrator with full management access');

-- 2. Demo users ----------------------------------------------------------
INSERT INTO users (full_name, email, password_hash, phone, bio, is_active, email_verified)
VALUES ('LUMI Administrator', 'admin@lumi.local',
        '$2b$10$uOiXa4ZxvCbMAvv5oniNmeHJA41e8WcqS0todIRkyf.0ADlYl/JxG',
        '+92-300-0000000', 'Seeded demo administrator account.', 1, 1);

INSERT INTO users (full_name, email, password_hash, phone, bio, is_active, email_verified)
VALUES ('Demo User', 'demo@lumi.local',
        '$2b$10$uOiXa4ZxvCbMAvv5oniNmeHJA41e8WcqS0todIRkyf.0ADlYl/JxG',
        '+92-300-0000001', 'Seeded demo standard user account.', 1, 1);

-- 3. User-role assignments ----------------------------------------------
INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r
WHERE u.email = 'admin@lumi.local' AND r.role_name = 'ADMIN';

INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r
WHERE u.email = 'admin@lumi.local' AND r.role_name = 'USER';

INSERT INTO user_roles (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r
WHERE u.email = 'demo@lumi.local' AND r.role_name = 'USER';

-- 4. Service categories --------------------------------------------------
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Education',            'education',            'Learning resources, study guidance and academic information.', 'GraduationCap', 1);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Technology',           'technology',           'Software, devices, troubleshooting and digital tools.',        'Cpu',           2);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Healthcare Information','healthcare',          'General health information and wellness guidance.',            'HeartPulse',    3);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Travel',               'travel',               'Trip planning, destinations and travel assistance.',           'Plane',         4);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Finance Information',  'finance',              'General financial literacy and budgeting information.',        'Wallet',        5);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('Customer Support',     'customer-support',     'Help with accounts, orders and service issues.',               'Headphones',    6);
INSERT INTO service_categories (name, slug, description, icon, display_order) VALUES
  ('General Assistance',   'general-assistance',   'Everyday questions and general-purpose help.',                 'Sparkles',      7);

-- 5. Services (12 sample services) --------------------------------------
INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Study Planner', 'study-planner',
       'Build a simple weekly study plan and track your progress.',
       'The Study Planner helps you organise subjects, deadlines and revision sessions into a clear weekly schedule. Ask LUMI for tips on time management, exam preparation and prioritising tasks.',
       'CalendarCheck', 'AVAILABLE', 1
FROM service_categories c WHERE c.slug = 'education';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Course & Career Guidance', 'course-career-guidance',
       'Explore study paths and career options with guided questions.',
       'Get general guidance on choosing courses, building skills and understanding common career paths. LUMI provides informational suggestions, not personalised professional advice.',
       'Compass', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'education';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Device Troubleshooting', 'device-troubleshooting',
       'Step-by-step help for common computer and phone problems.',
       'Describe a device problem and LUMI will walk you through common troubleshooting steps such as restarting services, checking connectivity and updating software.',
       'Wrench', 'AVAILABLE', 1
FROM service_categories c WHERE c.slug = 'technology';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Software & App Help', 'software-app-help',
       'Guidance on installing, updating and using common applications.',
       'Ask about software installation, account setup, file formats and everyday app usage. For account-specific issues, LUMI can escalate to a support ticket.',
       'AppWindow', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'technology';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Health & Wellness Information', 'health-wellness-info',
       'General wellness information and healthy-habit guidance.',
       'Provides general, educational health information such as sleep, nutrition and exercise basics. It is not medical advice and does not replace a qualified healthcare professional.',
       'HeartPulse', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'healthcare';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Symptom Information Guide', 'symptom-information-guide',
       'Learn about common symptoms and when to seek professional care.',
       'Offers general information about common symptoms and guidance on when to contact a doctor. Always consult a licensed professional for diagnosis or treatment.',
       'Stethoscope', 'LIMITED', 0
FROM service_categories c WHERE c.slug = 'healthcare';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Trip Planning Assistant', 'trip-planning-assistant',
       'Plan destinations, packing lists and travel checklists.',
       'Helps you organise a trip: destination ideas, packing checklists, itinerary structure and general travel preparation tips.',
       'Plane', 'AVAILABLE', 1
FROM service_categories c WHERE c.slug = 'travel';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Travel Document Checklist', 'travel-document-checklist',
       'Understand common travel documents and preparation steps.',
       'Explains common travel documents such as passports, visas and tickets at a general level. Always verify requirements with official authorities.',
       'FileCheck', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'travel';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Budgeting Basics', 'budgeting-basics',
       'Learn simple budgeting methods and money-saving habits.',
       'Educational content on budgeting, saving and tracking expenses. LUMI does not provide personalised financial or investment advice.',
       'Wallet', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'finance';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Financial Literacy Guide', 'financial-literacy-guide',
       'Understand common financial terms and concepts.',
       'Explains general financial concepts such as interest, inflation and savings in simple language for learning purposes only.',
       'BookOpen', 'AVAILABLE', 0
FROM service_categories c WHERE c.slug = 'finance';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'Account & Order Support', 'account-order-support',
       'Get help with account access, orders and service requests.',
       'Assists with common account and order questions. If the issue needs a person, LUMI can create a support ticket and escalate it to the support team.',
       'Headphones', 'AVAILABLE', 1
FROM service_categories c WHERE c.slug = 'customer-support';

INSERT INTO services (category_id, name, slug, short_desc, description, icon, availability, is_featured)
SELECT c.category_id, 'General Q&A Assistant', 'general-qa-assistant',
       'Ask everyday questions and get clear, helpful answers.',
       'A general-purpose assistant for everyday questions, explanations and quick guidance across many topics.',
       'Sparkles', 'AVAILABLE', 1
FROM service_categories c WHERE c.slug = 'general-assistance';

-- 6. FAQs ----------------------------------------------------------------
INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'How do I create a study plan?',
       'Open the Study Planner service, list your subjects and deadlines, then ask LUMI to suggest a weekly schedule. You can adjust it at any time.', 1
FROM services s WHERE s.slug = 'study-planner';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'Can LUMI write my assignment for me?',
       'No. LUMI is a learning assistant. It can explain concepts, suggest study strategies and help you understand material, but it will not do graded work for you.', 2
FROM services s WHERE s.slug = 'study-planner';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'My device will not turn on. What should I check first?',
       'Check the power source and cable, try a different outlet, and hold the power button for 10 seconds. If it still does not start, describe the device and symptoms in chat.', 1
FROM services s WHERE s.slug = 'device-troubleshooting';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'Is the health information medical advice?',
       'No. Health content is general and educational only. For diagnosis, treatment or emergencies, contact a qualified healthcare professional.', 1
FROM services s WHERE s.slug = 'health-wellness-info';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'Can LUMI book flights or hotels?',
       'LUMI helps you plan and prepare, but it does not make bookings or payments. Use official booking providers for reservations.', 1
FROM services s WHERE s.slug = 'trip-planning-assistant';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'Does LUMI give investment advice?',
       'No. Finance content is educational only and is not personalised financial or investment advice. Consult a licensed advisor for decisions.', 1
FROM services s WHERE s.slug = 'budgeting-basics';

INSERT INTO faqs (service_id, question, answer, display_order)
SELECT s.service_id, 'How do I escalate a chat to a human?',
       'If LUMI cannot resolve your issue, choose "Escalate to support" in the chat. A support ticket is created and the team is notified.', 1
FROM services s WHERE s.slug = 'account-order-support';

-- 7. Dialogflow settings (single row, NOT configured) -------------------
-- singleton_key defaults to 'Y'; the UNIQUE constraint on it makes a second
-- row impossible (ORA-00001).
INSERT INTO dialogflow_settings (language_code, fallback_message, escalation_enabled, escalation_message, context_lifespan, connection_status)
VALUES ('en',
        'I am not sure I understood that. Could you rephrase, or ask me to connect you with support?',
        1,
        'I can create a support ticket so a human agent can help you.',
        5,
        'NOT_CONFIGURED');

-- 8. Sample announcement ------------------------------------------------
INSERT INTO announcements (title, body, audience, is_published, published_at, created_by)
SELECT 'Welcome to LUMI', 'LUMI is your intelligent multi-service assistant. Explore the service catalogue or start a chat to get help.', 'ALL', 1, SYSTIMESTAMP, u.user_id
FROM users u WHERE u.email = 'admin@lumi.local';

COMMIT;
