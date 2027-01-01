import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface AuthResponse {
  token: string;
  userId: number;
  companyId: number;
  companyName: string;
  displayName: string;
  email: string;
  role: string;
}

export interface DocumentResponse {
  id: number;
  originalFilename: string;
  sizeBytes: number;
  sha256: string;
  status: string;
  invoiceId: number | null;
  errorMessage: string | null;
  attemptCount: number;
  createdAt: string;
  promptVersion: string | null;
  modelName: string | null;
  duplicate: boolean;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
}

export interface ReviewDetail {
  documentId: number;
  documentStatus: string;
  originalFilename: string;
  extractedText: string | null;
  invoice: any;
  validation: {
    status: string;
    score: number;
    issues: { code: string; severity: string; field: string; message: string }[];
  } | null;
  corrections: { field: string; oldValue: string; newValue: string; createdAt: string }[];
  reviewNote: string | null;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly baseUrl = window.location.hostname === 'localhost'
    ? 'http://localhost:8081/api'
    : '/api';

  constructor(private http: HttpClient) {}

  get token(): string | null {
    return localStorage.getItem('extracta-token');
  }

  setSession(auth: AuthResponse): void {
    localStorage.setItem('extracta-token', auth.token);
    localStorage.setItem('extracta-user', JSON.stringify(auth));
  }

  session(): AuthResponse | null {
    const raw = localStorage.getItem('extracta-user');
    return raw ? JSON.parse(raw) as AuthResponse : null;
  }

  logout(): void {
    localStorage.removeItem('extracta-token');
    localStorage.removeItem('extracta-user');
  }

  private headers(): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.token ?? ''}` });
  }

  register(payload: any): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/register`, payload);
  }

  login(payload: any): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, payload);
  }

  documents(): Observable<PageResponse<DocumentResponse>> {
    return this.http.get<PageResponse<DocumentResponse>>(`${this.baseUrl}/documents?size=50`, { headers: this.headers() });
  }

  upload(file: File): Observable<DocumentResponse> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<DocumentResponse>(`${this.baseUrl}/documents`, form, { headers: this.headers() });
  }

  process(id: number): Observable<DocumentResponse> {
    return this.http.post<DocumentResponse>(`${this.baseUrl}/documents/${id}/process`, {}, { headers: this.headers() });
  }

  review(id: number): Observable<ReviewDetail> {
    return this.http.get<ReviewDetail>(`${this.baseUrl}/review/${id}`, { headers: this.headers() });
  }

  updateReview(id: number, payload: any): Observable<ReviewDetail> {
    return this.http.put<ReviewDetail>(`${this.baseUrl}/review/${id}`, payload, { headers: this.headers() });
  }

  approve(id: number): Observable<DocumentResponse> {
    return this.http.post<DocumentResponse>(`${this.baseUrl}/review/${id}/approve`, {}, { headers: this.headers() });
  }

  reject(id: number, reason: string): Observable<DocumentResponse> {
    return this.http.post<DocumentResponse>(`${this.baseUrl}/review/${id}/reject`, { reason }, { headers: this.headers() });
  }

  exportJson(id: number): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/export/documents/${id}.json`, { headers: this.headers() });
  }

  sendToRechnungPilot(id: number): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/export/documents/${id}/send-to-rechnungpilot`, {}, { headers: this.headers() });
  }

  exportCsv(ids: number[]): Observable<Blob> {
    return this.http.post(`${this.baseUrl}/export/documents.csv`, ids, {
      headers: this.headers(),
      responseType: 'blob'
    });
  }
}
