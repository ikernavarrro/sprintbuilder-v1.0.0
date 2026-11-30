(() => {
  'use strict';

  const AUTO_DISMISS_MS = 5000;
  const CONFIRM_MODAL_ID = 'sbConfirmModal';

  /**
   * Lee las etiquetas meta CSRF inyectadas en el layout y devuelve las cabeceras
   * listas para usar en peticiones fetch().
   */
  function getCsrfHeaders() {
    const tokenMeta = document.querySelector('meta[name="_csrf"]');
    const headerMeta = document.querySelector('meta[name="_csrf_header"]');

    const token = tokenMeta ? tokenMeta.getAttribute('content') : null;
    const headerName = headerMeta ? headerMeta.getAttribute('content') : null;

    if (!token || !headerName) {
      return {};
    }

    return { [headerName]: token };
  }

  window.SprintBuilder = {
    getCsrfHeaders
  };

  /**
   * Programa el autocierre suave tras 5 segundos para alertas flash .alert-dismissible.
   */
  function initAutoDismissAlerts() {
    const alerts = document.querySelectorAll('.alert.alert-dismissible, .alert-dismissible');

    alerts.forEach((alertEl) => {
      window.setTimeout(() => {
        if (!document.body.contains(alertEl)) {
          return;
        }

        if (window.bootstrap && window.bootstrap.Alert) {
          window.bootstrap.Alert.getOrCreateInstance(alertEl).close();
        } else {
          alertEl.classList.remove('show');
          window.setTimeout(() => {
            if (alertEl.parentNode) {
              alertEl.parentNode.removeChild(alertEl);
            }
          }, 250);
        }
      }, AUTO_DISMISS_MS);
    });
  }

  /**
   * Marca como activo el enlace correspondiente en la barra de navegación.
   */
  function initActiveNavLink() {
    const currentPath = window.location.pathname;
    const navLinks = document.querySelectorAll('.sb-nav-link[href]');

    navLinks.forEach((link) => {
      const href = link.getAttribute('href');
      if (!href) {
        return;
      }

      const isRoot = href === '/' || href === '/dashboard';
      const isActive = isRoot
        ? currentPath === '/' || currentPath === '/dashboard'
        : currentPath === href || currentPath.startsWith(href + '/');

      if (isActive) {
        link.classList.add('active');
        link.setAttribute('aria-current', 'page');
      }
    });
  }

  /**
   * Crea (si no existe) y devuelve el modal reutilizable de confirmación.
   */
  function getOrCreateConfirmModal() {
    let modalEl = document.getElementById(CONFIRM_MODAL_ID);
    if (modalEl) {
      return modalEl;
    }

    modalEl = document.createElement('div');
    modalEl.id = CONFIRM_MODAL_ID;
    modalEl.className = 'modal fade';
    modalEl.tabIndex = -1;
    modalEl.setAttribute('aria-hidden', 'true');
    modalEl.setAttribute('aria-labelledby', 'sbConfirmModalTitle');

    modalEl.innerHTML = `
      <div class="modal-dialog modal-dialog-centered modal-sm">
        <div class="modal-content sb-modal-content">
          <div class="modal-header border-0 pb-1">
            <h5 class="modal-title fs-6 fw-semibold d-flex align-items-center gap-2" id="sbConfirmModalTitle">
              <i class="bi bi-question-circle text-primary"></i>
              <span>Confirmar acción</span>
            </h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
          </div>
          <div class="modal-body pt-2 pb-3">
            <p class="mb-0 small text-secondary" id="sbConfirmModalMessage"></p>
          </div>
          <div class="modal-footer border-0 pt-0 d-flex justify-content-end gap-2">
            <button type="button" class="btn btn-apple-secondary btn-sm" data-bs-dismiss="modal">Cancelar</button>
            <button type="button" class="btn btn-apple-primary btn-sm" id="sbConfirmModalAcceptBtn">Confirmar</button>
          </div>
        </div>
      </div>
    `;

    document.body.appendChild(modalEl);
    return modalEl;
  }

  /**
   * Intercepta formularios con data-confirm="mensaje" y muestra una confirmación
   * elegante con modal Bootstrap reutilizable.
   */
  function initFormConfirmations() {
    let pendingForm = null;
    let pendingSubmitter = null;
    let modalInstance = null;

    document.addEventListener('submit', (event) => {
      const form = event.target;
      if (!(form instanceof HTMLFormElement)) {
        return;
      }

      const submitter = event.submitter || null;
      const message = form.getAttribute('data-confirm') || (submitter ? submitter.getAttribute('data-confirm') : null);
      if (!message) {
        return;
      }

      if (form.dataset.sbConfirmed === 'true') {
        delete form.dataset.sbConfirmed;
        return;
      }

      event.preventDefault();

      if (!window.bootstrap || !window.bootstrap.Modal) {
        if (window.confirm(message)) {
          form.dataset.sbConfirmed = 'true';
          submitConfirmedForm(form, submitter);
        }
        return;
      }

      const modalEl = getOrCreateConfirmModal();
      const messageEl = modalEl.querySelector('#sbConfirmModalMessage');
      const acceptBtn = modalEl.querySelector('#sbConfirmModalAcceptBtn');
      const titleIcon = modalEl.querySelector('#sbConfirmModalTitle i');

      if (messageEl) {
        messageEl.textContent = message;
      }

      const isDestructive = form.dataset.confirmVariant === 'danger' ||
        /elimin|borr|desactiv|quitar|desvincular|cerrar/i.test(message);

      if (acceptBtn) {
        acceptBtn.classList.remove('btn-apple-primary', 'btn-apple-danger');
        acceptBtn.classList.add(isDestructive ? 'btn-apple-danger' : 'btn-apple-primary');
        acceptBtn.textContent = form.dataset.confirmAccept || (isDestructive ? 'Sí, continuar' : 'Confirmar');
      }

      if (titleIcon) {
        titleIcon.className = isDestructive
          ? 'bi bi-exclamation-triangle-fill text-danger'
          : 'bi bi-question-circle-fill text-primary';
      }

      pendingForm = form;
      pendingSubmitter = submitter;

      if (!modalEl.dataset.sbInitialized) {
        modalEl.dataset.sbInitialized = 'true';

        acceptBtn?.addEventListener('click', () => {
          const targetForm = pendingForm;
          const targetSubmitter = pendingSubmitter;
          pendingForm = null;
          pendingSubmitter = null;

          if (modalInstance) {
            modalInstance.hide();
          }

          if (targetForm) {
            targetForm.dataset.sbConfirmed = 'true';
            submitConfirmedForm(targetForm, targetSubmitter);
          }
        });

        modalEl.addEventListener('hidden.bs.modal', () => {
          pendingForm = null;
          pendingSubmitter = null;
        });
      }

      modalInstance = window.bootstrap.Modal.getOrCreateInstance(modalEl);
      modalInstance.show();
    });
  }

  function submitConfirmedForm(form, submitter) {
    if (submitter && form.contains(submitter) && !submitter.disabled && typeof form.requestSubmit === 'function') {
      form.requestSubmit(submitter);
    } else {
      form.submit();
    }
  }

  document.addEventListener('DOMContentLoaded', () => {
    initAutoDismissAlerts();
    initActiveNavLink();
    initFormConfirmations();
  });
})();
