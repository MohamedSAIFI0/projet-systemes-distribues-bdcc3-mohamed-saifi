import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { AdvisorDashboardComponent } from './components/advisor-dashboard/advisor-dashboard.component';
import { ClientDemandesComponent } from './components/client-demandes/client-demandes.component';
import { ClientSimulateurComponent } from './components/client-simulateur/client-simulateur.component';
import { ClientTelegramComponent } from './components/client-telegram/client-telegram.component';
import { LoginComponent } from './components/login/login.component';
import { advisorGuard, clientGuard } from './guards/role.guard';
import { AuthService } from './services/auth.service';

export const routes: Routes = [
  {
    path: 'login',
    component: LoginComponent
  },
  {
    path: 'client',
    canActivate: [clientGuard],
    children: [
      { path: 'simulateur', component: ClientSimulateurComponent },
      { path: 'demandes', component: ClientDemandesComponent },
      { path: 'telegram', component: ClientTelegramComponent },
      { path: '', pathMatch: 'full', redirectTo: 'simulateur' }
    ]
  },
  {
    path: 'conseiller',
    canActivate: [advisorGuard],
    children: [
      { path: 'tableau-de-bord', component: AdvisorDashboardComponent },
      { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' }
    ]
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: () => {
      const auth = inject(AuthService);
      if (!auth.isAuthenticated()) {
        return '/login';
      }
      return auth.isAdvisor() ? '/conseiller/tableau-de-bord' : '/client/simulateur';
    }
  },
  {
    path: '**',
    redirectTo: ''
  }
];
