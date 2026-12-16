import { Routes } from '@angular/router';
import { AnnouncementList } from './pages/announcement-list/announcement-list';
import { guestGuard, loggedInGuard } from './services/auth.guards';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'announcements' },

  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login').then((module) => module.Login),
    title: 'Log in | SafePaws',
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/register/register').then((module) => module.Register),
    title: 'Create account | SafePaws',
  },
  {
    path: 'announcements',
    component: AnnouncementList,
    title: 'Announcements | SafePaws',
  },
  {
    path: 'announcements/new',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/announcement-form/announcement-form').then(
        (module) => module.AnnouncementForm,
      ),
    title: 'Post announcement | SafePaws',
  },
  {
    path: 'announcements/:id/edit',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/announcement-form/announcement-form').then(
        (module) => module.AnnouncementForm,
      ),
    title: 'Edit announcement | SafePaws',
  },
  {
    path: 'announcements/:id/boost',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/boost-checkout/boost-checkout').then((module) => module.BoostCheckout),
    title: 'Boost announcement | SafePaws',
  },
  {
    path: 'announcements/:id',
    // A notification can open another announcement from this page.
    data: { reloadOnParamChange: true },
    loadComponent: () =>
      import('./pages/announcement-details/announcement-details').then(
        (module) => module.AnnouncementDetails,
      ),
    title: 'Announcement | SafePaws',
  },
  {
    path: 'messages/:announcementId/:withUserId',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/conversation/conversation').then((module) => module.ConversationPage),
    title: 'Conversation | SafePaws',
  },
  {
    path: 'messages',
    canActivate: [loggedInGuard],
    loadComponent: () => import('./pages/messages/messages').then((module) => module.Messages),
    title: 'Messages | SafePaws',
  },
  {
    path: 'notifications/settings',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/notification-settings/notification-settings').then(
        (module) => module.NotificationSettings,
      ),
    title: 'Notification settings | SafePaws',
  },
  {
    path: 'notifications',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/notifications/notifications').then((module) => module.Notifications),
    title: 'Notifications | SafePaws',
  },
  {
    path: 'profile',
    canActivate: [loggedInGuard],
    loadComponent: () => import('./pages/profile/profile').then((module) => module.Profile),
    title: 'My profile | SafePaws',
  },
  {
    path: 'about',
    loadComponent: () => import('./pages/about/about').then((module) => module.About),
    title: 'About | SafePaws',
  },
  {
    path: 'support',
    loadComponent: () => import('./pages/support/support').then((module) => module.Support),
    title: 'Support our platform | SafePaws',
  },
  {
    path: 'tag/checkout',
    canActivate: [loggedInGuard],
    loadComponent: () =>
      import('./pages/tag-checkout/tag-checkout').then((module) => module.TagCheckout),
    title: 'Checkout | SafePaws',
  },
  {
    path: 'tag',
    loadComponent: () => import('./pages/tag/tag').then((module) => module.TagPage),
    title: 'SafePaws Tag | SafePaws',
  },
  {
    path: 'map',
    loadComponent: () => import('./pages/map-page/map-page').then((module) => module.MapPage),
    title: 'Map | SafePaws',
  },

  {
    path: '**',
    loadComponent: () => import('./pages/not-found/not-found').then((module) => module.NotFound),
    title: 'Page not found | SafePaws',
  },
];
