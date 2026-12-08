import {HttpInterceptorFn} from "@angular/common/http";
import {inject} from "@angular/core";
import {OidcSecurityService} from "angular-auth-oidc-client";
import {catchError, of, switchMap} from "rxjs";

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(OidcSecurityService);

  return authService.getAccessToken().pipe(
    catchError(() => of('')),
    switchMap(token => {
      if (!token) {
        return next(req);
      }

      return next(req.clone({
        setHeaders: {Authorization: `Bearer ${token}`}
      }));
    })
  );
};
