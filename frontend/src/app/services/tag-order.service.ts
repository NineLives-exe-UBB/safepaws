import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { TagOrderRequest, TagOrderResponse } from '../models/tag.model';

@Injectable({
  providedIn: 'root',
})
export class TagOrderService {
  private readonly http = inject(HttpClient);

  /** The backend calculates the prices, charges a card order and sends the confirmation email. */
  placeOrder(request: TagOrderRequest): Observable<TagOrderResponse> {
    return this.http.post<TagOrderResponse>(`${environment.apiUrl}/api/tag-orders`, request);
  }
}
