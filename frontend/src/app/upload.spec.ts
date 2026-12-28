import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { Upload } from './upload';

it('prevents duplicate posts and retries a failed upload', () => {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  const ui = TestBed.createComponent(Upload).componentInstance;
  const http = TestBed.inject(HttpTestingController);
  ui.select([new File(['x'], 'x.exe')] as unknown as FileList);
  expect(ui.failed()).toBe(true);
  ui.file = new File(['x'], 'x.csv');
  ui.send();
  ui.send();
  const url = 'http://localhost:8080/api/files/upload';
  http.expectOne(url).flush({}, { status: 400, statusText: 'invalid' });
  expect(ui.busy()).toBe(false);
  ui.send();
  http.expectOne(url).flush({ validated: 1 });
  expect(ui.file).toBeUndefined();
  http.verify();
});
