import { routes } from './app.routes';

describe('routes', () => {
  const lazyRoutes = routes.filter((route) => route.loadComponent);

  it.each(lazyRoutes.map((route) => [route.path, route] as const))(
    'should load the page of /%s',
    async (_path, route) => {
      const page = await route.loadComponent!();

      expect(page).toBeTruthy();
    },
  );
});
