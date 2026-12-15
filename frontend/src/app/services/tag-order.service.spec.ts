import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { TagOrderRequest, TagOrderResponse } from '../models/tag.model';
import { TagOrderService } from './tag-order.service';

describe('TagOrderService', () => {
  let service: TagOrderService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(TagOrderService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpController.verify();
  });

  it('should post the order to /api/tag-orders', () => {
    const request: TagOrderRequest = {
      petName: 'Mira',
      shape: 'HEART',
      color: 'GOLD',
      quantity: 2,
      fullName: 'Ana Pop',
      email: null,
      phone: '0712345678',
      address: 'Str. Florilor 12',
      city: 'Cluj-Napoca',
      county: 'Cluj',
      postalCode: '400000',
      paymentMethod: 'CASH_ON_DELIVERY',
      card: null,
    };
    const response = { orderNumber: 'SP-2026-0001', total: 104 } as TagOrderResponse;
    let result: TagOrderResponse | undefined;

    service.placeOrder(request).subscribe((order) => (result = order));

    const call = httpController.expectOne(`${environment.apiUrl}/api/tag-orders`);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush(response);

    expect(result).toEqual(response);
  });
});
