import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, AuthResponse, DocumentResponse, ReviewDetail } from './api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  user: AuthResponse | null = null;
  mode: 'login' | 'register' = 'login';
  authForm = {
    companyName: 'Café Limmat GmbH',
    displayName: 'Davide Pinna',
    email: window.location.hostname === 'localhost' ? '' : 'demo@extracta.davidepinna.dev',
    password: window.location.hostname === 'localhost' ? '' : 'extracta-demo-2027'
  };
  documents: DocumentResponse[] = [];
  selected: ReviewDetail | null = null;
  edit: any = null;
  rejectReason = '';
  message = '';
  error = '';
  loading = false;

  constructor(private api: ApiService, private cdr: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.user = this.api.session();
    if (this.user) {
      this.loadDocuments();
    }
  }

  submitAuth(): void {
    this.loading = true;
    this.error = '';
    const request = this.mode === 'register'
      ? this.api.register(this.authForm)
      : this.api.login({ email: this.authForm.email, password: this.authForm.password });
    request.subscribe({
      next: auth => {
        this.api.setSession(auth);
        this.user = auth;
        this.loading = false;
        this.message = `Welcome, ${auth.displayName}`;
        this.loadDocuments();
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Authentication failed';
      }
    });
  }

  logout(): void {
    this.api.logout();
    this.user = null;
    this.documents = [];
    this.selected = null;
  }

  loadDocuments(): void {
    this.api.documents().subscribe({
      next: page => this.documents = page.content,
      error: () => this.error = 'Could not load documents'
    });
  }

  onFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.loading = true;
    this.api.upload(file).subscribe({
      next: doc => {
        this.loading = false;
        this.message = doc.duplicate ? 'Duplicate document already exists' : 'Document uploaded and processing started';
        this.loadDocuments();
        setTimeout(() => this.loadDocuments(), 2500);
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Upload failed';
      }
    });
    input.value = '';
  }

  openReview(doc: DocumentResponse): void {
    this.api.review(doc.id).subscribe({
      next: detail => {
        this.selected = detail;
        this.edit = detail.invoice ? JSON.parse(JSON.stringify(detail.invoice)) : null;
        if (this.edit) {
          this.edit.baseAmount = detail.invoice.baseAmount;
          this.edit.taxAmount = detail.invoice.taxAmount;
          this.edit.totalAmount = detail.invoice.totalAmount;
        }
      },
      error: err => this.error = err.error?.message ?? 'Could not load review'
    });
  }

  saveReview(): void {
    if (!this.selected || !this.edit) return;
    const payload = {
      issuer: this.edit.issuer,
      issuerId: this.edit.issuerId,
      client: this.edit.client,
      clientId: this.edit.clientId,
      invoiceDate: this.edit.invoiceDate,
      dueDate: this.edit.dueDate,
      invoiceNumber: this.edit.invoiceNumber,
      baseAmount: Number(this.edit.baseAmount),
      taxAmount: Number(this.edit.taxAmount),
      totalAmount: Number(this.edit.totalAmount),
      currency: this.edit.currency,
      paymentIban: this.edit.paymentIban,
      qrIban: this.edit.qrIban,
      paymentReference: this.edit.paymentReference,
      referenceType: this.edit.referenceType,
      lines: (this.edit.lines ?? []).map((line: any) => ({
        description: line.description,
        price: Number(line.price),
        quantity: Number(line.quantity),
        total: Number(line.total)
      }))
    };
    this.api.updateReview(this.selected.documentId, payload).subscribe({
      next: detail => {
        this.selected = detail;
        this.edit = JSON.parse(JSON.stringify(detail.invoice));
        this.message = 'Corrections saved and invoice revalidated';
        this.loadDocuments();
      },
      error: err => this.error = err.error?.message ?? 'Could not save corrections'
    });
  }

  approve(): void {
    if (!this.selected) return;
    this.api.approve(this.selected.documentId).subscribe({
      next: () => {
        this.message = 'Document approved';
        this.selected = null;
        this.loadDocuments();
      },
      error: err => this.error = err.error?.message ?? 'Approval failed'
    });
  }

  reject(): void {
    if (!this.selected || !this.rejectReason.trim()) return;
    this.api.reject(this.selected.documentId, this.rejectReason).subscribe({
      next: () => {
        this.message = 'Document rejected';
        this.selected = null;
        this.rejectReason = '';
        this.loadDocuments();
      },
      error: err => this.error = err.error?.message ?? 'Rejection failed'
    });
  }

  retry(doc: DocumentResponse): void {
    this.api.process(doc.id).subscribe({
      next: () => {
        this.message = 'Processing restarted';
        setTimeout(() => this.loadDocuments(), 2500);
      },
      error: err => this.error = err.error?.message ?? 'Retry failed'
    });
  }

  downloadJson(doc: DocumentResponse): void {
    this.api.exportJson(doc.id).subscribe({
      next: data => this.download(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }), `extracta-${doc.id}.json`),
      error: err => this.error = err.error?.message ?? 'Export failed'
    });
  }

  sendToRechnungPilot(doc: DocumentResponse): void {
    this.loading = true;
    this.error = '';
    this.api.sendToRechnungPilot(doc.id).subscribe({
      next: result => {
        this.loading = false;
        this.message = result.replayed
          ? `Already in RechnungPilot as draft invoice #${result.invoiceId}`
          : `Sent to RechnungPilot as draft invoice #${result.invoiceId} · CHF ${result.totalGross}`;
        this.cdr.detectChanges();
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Could not send to RechnungPilot';
        this.cdr.detectChanges();
      }
    });
  }

  downloadCsv(): void {
    const ids = this.documents.filter(doc => doc.status === 'APPROVED').map(doc => doc.id);
    if (!ids.length) {
      this.error = 'No approved documents to export';
      return;
    }
    this.api.exportCsv(ids).subscribe({
      next: blob => this.download(blob, 'extracta-invoices.csv'),
      error: () => this.error = 'CSV export failed'
    });
  }

  count(status: string): number {
    return this.documents.filter(doc => doc.status === status).length;
  }

  private download(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.click();
    URL.revokeObjectURL(url);
  }
}
