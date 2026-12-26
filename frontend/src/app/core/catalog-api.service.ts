import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface ApplicationView {
  id: number;
  code: string;
  name: string;
  active: boolean;
  tags: string[];
}
export interface Page<T> { content: T[]; totalElements: number; totalPages: number; }

@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  applicationsPreview() {
    return this.http.get<Page<ApplicationView>>('/gateway/application-service/api/applications', { params: { page: 0, size: 5 } });
  }
}
