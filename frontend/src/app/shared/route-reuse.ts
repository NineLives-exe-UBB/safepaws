import { ActivatedRouteSnapshot, BaseRouteReuseStrategy } from '@angular/router';

/**
 * Angular keeps a page when only the parameters of its address change. A page that reads them once
 * would keep showing the old one, so a route with `data: { reloadOnParamChange: true }` is created
 * again, for example when a notification opens an announcement from another announcement.
 */
export class ReloadOnParamChange extends BaseRouteReuseStrategy {
  override shouldReuseRoute(future: ActivatedRouteSnapshot, current: ActivatedRouteSnapshot) {
    if (!super.shouldReuseRoute(future, current)) {
      return false;
    }

    return (
      !future.routeConfig?.data?.['reloadOnParamChange'] ||
      JSON.stringify(future.params) === JSON.stringify(current.params)
    );
  }
}
