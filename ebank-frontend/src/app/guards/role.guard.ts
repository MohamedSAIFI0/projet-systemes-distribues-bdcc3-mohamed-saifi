import { Injectable, inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Injectable({ providedIn: 'root' })
class RoleAccess {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  canActivate(requiredRole: 'CLIENT' | 'CONSEILLER'): boolean {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigateByUrl('/login');
      return false;
    }
    const allowed = requiredRole === 'CLIENT' ? this.auth.isClient() : this.auth.isAdvisor();
    if (allowed) {
      return true;
    }
    if (this.auth.isAdvisor()) {
      void this.router.navigateByUrl('/conseiller');
    } else if (this.auth.isClient()) {
      void this.router.navigateByUrl('/client');
    }
    return false;
  }
}

export const clientGuard: CanActivateFn = () => inject(RoleAccess).canActivate('CLIENT');
export const advisorGuard: CanActivateFn = () => inject(RoleAccess).canActivate('CONSEILLER');
