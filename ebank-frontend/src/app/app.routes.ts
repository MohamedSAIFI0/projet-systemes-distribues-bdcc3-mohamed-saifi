import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { AdvisorDashboardComponent } from './components/advisor-dashboard/advisor-dashboard.component';
import { ClientSpaceComponent } from './components/client-space/client-space.component';
import { advisorGuard, clientGuard } from './guards/role.guard';
import { AuthService } from './services/auth.service';

export const routes: Routes = [
  {
    path: 'client',
    component: ClientSpaceComponent,
    canActivate: [clientGuard]
  },
  {
    path: 'conseiller',
    component: AdvisorDashboardComponent,
    canActivate: [advisorGuard]
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: () => {
      const auth = inject(AuthService);
      return auth.isAdvisor() ? '/conseiller' : '/client';
    }
  },
  {
    path: '**',
    redirectTo: ''
  }
];
