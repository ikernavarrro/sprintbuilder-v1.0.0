(() => {
  'use strict';

  /**
   * Muestra una alerta roja estilo Apple en el contenedor del tablero sin recargar la página.
   */
  function showKanbanError(message) {
    const container = document.getElementById('kanbanToastContainer');
    if (!container) {
      window.alert(message);
      return;
    }

    const alertEl = document.createElement('div');
    alertEl.className = 'alert sb-alert sb-alert-danger alert-dismissible fade show d-flex align-items-center gap-2 mb-2';
    alertEl.setAttribute('role', 'alert');

    const icon = document.createElement('i');
    icon.className = 'bi bi-exclamation-circle-fill sb-alert-icon fs-5 flex-shrink-0';

    const text = document.createElement('span');
    text.textContent = message || 'No se pudo completar la operación.';

    const closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'btn-close ms-auto';
    closeBtn.setAttribute('data-bs-dismiss', 'alert');
    closeBtn.setAttribute('aria-label', 'Cerrar');

    alertEl.append(icon, text, closeBtn);
    container.replaceChildren(alertEl);

    window.setTimeout(() => {
      if (!document.body.contains(alertEl)) {
        return;
      }
      if (window.bootstrap && window.bootstrap.Alert) {
        window.bootstrap.Alert.getOrCreateInstance(alertEl).close();
      } else {
        alertEl.remove();
      }
    }, 5500);
  }

  /**
   * Recalcula el contador de tarjetas y estado WIP de cada columna.
   */
  function refreshColumnStates() {
    const columns = document.querySelectorAll('.kanban-column');

    columns.forEach((column) => {
      const body = column.querySelector('.kanban-column-body');
      const countEl = column.querySelector('.kanban-count');
      const wipBadge = column.querySelector('.kanban-wip-badge');
      const emptyPlaceholder = column.querySelector('.kanban-empty-placeholder');

      if (!body) {
        return;
      }

      const cards = Array.from(body.querySelectorAll('.kanban-card'));
      const totalCount = cards.length;
      const visibleCount = cards.filter((card) => !card.classList.contains('d-none')).length;

      if (countEl) {
        countEl.textContent = String(totalCount);
      }

      const rawWip = column.dataset.wip;
      const wipLimit = rawWip ? Number.parseInt(rawWip, 10) : null;

      const isOverWip = Number.isFinite(wipLimit) && wipLimit > 0 && totalCount > wipLimit;
      const isAtWip = Number.isFinite(wipLimit) && wipLimit > 0 && totalCount === wipLimit;

      column.classList.toggle('wip-exceeded', isOverWip);

      if (wipBadge) {
        wipBadge.classList.remove('sb-badge-inactivo', 'sb-badge-media', 'sb-badge-urgente');
        if (isOverWip) {
          wipBadge.classList.add('sb-badge-urgente');
        } else if (isAtWip) {
          wipBadge.classList.add('sb-badge-media');
        } else {
          wipBadge.classList.add('sb-badge-inactivo');
        }
      }

      if (emptyPlaceholder) {
        emptyPlaceholder.classList.toggle('d-none', visibleCount > 0);
      }
    });
  }

  /**
   * Inicializa HTML5 Drag & Drop entre columnas Kanban.
   */
  function initDragAndDrop(boardEl) {
    const isBoardActive = boardEl.dataset.tableroActivo === 'true';
    if (!isBoardActive) {
      return;
    }

    let draggedCard = null;
    let sourceBody = null;
    let isRequestInFlight = false;

    boardEl.addEventListener('dragstart', (event) => {
      const card = event.target.closest('.kanban-card');
      if (!card || card.getAttribute('draggable') !== 'true') {
        return;
      }

      if (event.target.closest('select, button, input, textarea')) {
        event.preventDefault();
        return;
      }

      draggedCard = card;
      sourceBody = card.closest('.kanban-column-body');
      card.classList.add('dragging');

      if (event.dataTransfer) {
        event.dataTransfer.effectAllowed = 'move';
        event.dataTransfer.setData('text/plain', card.dataset.tareaId || '');
      }
    });

    boardEl.addEventListener('dragend', () => {
      if (draggedCard) {
        draggedCard.classList.remove('dragging');
      }
      document.querySelectorAll('.kanban-column.drag-over').forEach((col) => {
        col.classList.remove('drag-over');
      });
      draggedCard = null;
      sourceBody = null;
    });

    const columns = boardEl.querySelectorAll('.kanban-column');
    columns.forEach((column) => {
      const targetBody = column.querySelector('.kanban-column-body');
      if (!targetBody) {
        return;
      }

      column.addEventListener('dragover', (event) => {
        if (!draggedCard || isRequestInFlight) {
          return;
        }
        event.preventDefault();
        if (event.dataTransfer) {
          event.dataTransfer.dropEffect = 'move';
        }
        column.classList.add('drag-over');
      });

      column.addEventListener('dragleave', (event) => {
        if (event.relatedTarget && column.contains(event.relatedTarget)) {
          return;
        }
        column.classList.remove('drag-over');
      });

      column.addEventListener('drop', async (event) => {
        event.preventDefault();
        column.classList.remove('drag-over');

        if (!draggedCard || isRequestInFlight) {
          return;
        }

        const cardToMove = draggedCard;
        const originBody = sourceBody;
        const tareaId = cardToMove.dataset.tareaId || (event.dataTransfer ? event.dataTransfer.getData('text/plain') : '');
        const nuevaFaseId = targetBody.dataset.faseId;

        if (!tareaId || !nuevaFaseId || originBody === targetBody) {
          return;
        }

        isRequestInFlight = true;
        cardToMove.classList.add('opacity-50');

        try {
          const csrfHeaders = window.SprintBuilder && typeof window.SprintBuilder.getCsrfHeaders === 'function'
            ? window.SprintBuilder.getCsrfHeaders()
            : {};

          const response = await fetch(
            '/api/tareas/' + encodeURIComponent(tareaId) + '/fase?idNuevaFase=' + encodeURIComponent(nuevaFaseId),
            {
              method: 'PATCH',
              headers: {
                'Accept': 'application/json',
                ...csrfHeaders
              }
            }
          );

          const data = await response.json().catch(() => ({}));

          if (response.ok) {
            const placeholder = targetBody.querySelector('.kanban-empty-placeholder');
            if (placeholder) {
              targetBody.insertBefore(cardToMove, placeholder);
            } else {
              targetBody.appendChild(cardToMove);
            }

            const fallbackSelect = cardToMove.querySelector('.kanban-fallback-move select[name="idNuevaFase"]');
            if (fallbackSelect) {
              fallbackSelect.value = nuevaFaseId;
            }

            if (Object.prototype.hasOwnProperty.call(data, 'fechaCompletada')) {
              cardToMove.classList.toggle('kanban-card-completed', Boolean(data.fechaCompletada));
            }

            refreshColumnStates();
          } else if (response.status === 400 || response.status === 403 || !response.ok) {
            showKanbanError(data.error || 'No se pudo mover la tarea a la columna seleccionada.');
          }
        } catch (_err) {
          showKanbanError('Error de conexión al mover la tarea. Inténtalo de nuevo.');
        } finally {
          cardToMove.classList.remove('opacity-50');
          isRequestInFlight = false;
        }
      });
    });
  }

  /**
   * Inicializa el filtrado instantáneo en cliente por texto, grupo y prioridad.
   */
  function initFilters() {
    const textInput = document.getElementById('kanbanFilterText');
    const groupSelect = document.getElementById('kanbanFilterGroup');
    const prioritySelect = document.getElementById('kanbanFilterPriority');
    const resetBtn = document.getElementById('kanbanFilterReset');
    const visibleCountEl = document.getElementById('kanbanVisibleCount');

    if (!textInput && !groupSelect && !prioritySelect) {
      return;
    }

    function applyFilters() {
      const query = (textInput ? textInput.value : '').trim().toLowerCase();
      const groupId = groupSelect ? groupSelect.value : '';
      const priority = prioritySelect ? prioritySelect.value : '';

      const cards = document.querySelectorAll('#kanbanBoard .kanban-card');
      let shown = 0;

      cards.forEach((card) => {
        const cardGroup = card.dataset.grupoId || '';
        const cardPriority = card.dataset.prioridad || '';
        const cardName = (card.dataset.nombre || '').toLowerCase();
        const cardOwner = (card.dataset.responsable || '').toLowerCase();

        const matchesGroup = !groupId || cardGroup === groupId;
        const matchesPriority = !priority || cardPriority === priority;
        const matchesText = !query || cardName.includes(query) || cardOwner.includes(query);

        const isVisible = matchesGroup && matchesPriority && matchesText;
        card.classList.toggle('d-none', !isVisible);
        if (isVisible) {
          shown += 1;
        }
      });

      const hasActiveFilters = Boolean(query || groupId || priority);
      if (resetBtn) {
        resetBtn.classList.toggle('d-none', !hasActiveFilters);
      }
      if (visibleCountEl) {
        visibleCountEl.textContent = hasActiveFilters
          ? shown + ' de ' + cards.length + ' visibles'
          : cards.length + ' tareas';
      }

      refreshColumnStates();
    }

    textInput?.addEventListener('input', applyFilters);
    groupSelect?.addEventListener('change', applyFilters);
    prioritySelect?.addEventListener('change', applyFilters);

    resetBtn?.addEventListener('click', () => {
      if (textInput) textInput.value = '';
      if (groupSelect) groupSelect.value = '';
      if (prioritySelect) prioritySelect.value = '';
      applyFilters();
    });

    applyFilters();
  }

  document.addEventListener('DOMContentLoaded', () => {
    const boardEl = document.getElementById('kanbanBoard');
    refreshColumnStates();
    initFilters();
    if (boardEl) {
      initDragAndDrop(boardEl);
    }
  });
})();
