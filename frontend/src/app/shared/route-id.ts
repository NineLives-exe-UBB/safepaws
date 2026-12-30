import { ActivatedRoute } from '@angular/router';

/** The :id of the route as a positive whole number; undefined when it is missing or not a valid id. */
export function routeId(route: ActivatedRoute): number | undefined {
  const id = Number(route.snapshot.paramMap.get('id'));

  return Number.isInteger(id) && id > 0 ? id : undefined;
}
