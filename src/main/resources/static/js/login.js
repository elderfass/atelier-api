/* ATELIER · vista de inicio de sesión (diseños 1 y 2: escritorio y móvil). */
(function () {
  'use strict';
  const A = window.Atelier;

  A.vistas.login = function (raiz) {
    raiz.innerHTML =
      '<div class="login">' +
        '<section class="login-brand">' +
          '<div class="top">Facturación para talleres mecánicos</div>' +
          '<div>' + A.logo(64) +
            '<ul>' +
              '<li>' + A.icono('check', 20) + '<span>Una factura por cada vehículo que entra al taller.</span></li>' +
              '<li>' + A.icono('check', 20) + '<span>Servicios, repuestos y procedimientos extra sumados al total.</span></li>' +
              '<li>' + A.icono('check', 20) + '<span>Resúmenes contables semanales y mensuales de tu taller.</span></li>' +
            '</ul>' +
          '</div>' +
          '<div class="foot">Comprobantes de servicio y contabilidad básica.</div>' +
        '</section>' +
        '<section class="login-form-wrap">' +
          '<button type="button" class="ayuda" id="btn-ayuda">¿Necesitas ayuda?</button>' +
          '<div class="login-form-inner">' +
            '<h1>Iniciar sesión</h1>' +
            '<p class="sub">Ingresa con la cuenta de tu taller para facturar y consultar tu contabilidad.</p>' +
            '<form id="form-login" novalidate>' +
              '<div class="field"><label for="usuario">Correo electrónico</label>' +
                '<input id="usuario" name="usuario" type="text" inputmode="email" autocomplete="username" placeholder="correo@tutaller.com" autocapitalize="none"></div>' +
              '<div class="field"><label for="contrasena">Contraseña</label>' +
                '<div class="pass-wrap"><input id="contrasena" name="contrasena" type="password" autocomplete="current-password" placeholder="Tu contraseña">' +
                '<button type="button" id="ver-pass">Mostrar</button></div></div>' +
              '<div class="login-row"><label class="check"><input type="checkbox" id="recordar" checked> <span>Mantener sesión iniciada</span></label>' +
                '<button type="button" id="olvido">¿Olvidaste tu contraseña?</button></div>' +
              '<button class="btn silver block" type="submit" id="btn-entrar">Ingresar</button>' +
              '<p class="form-error" id="login-error" role="alert" hidden></p>' +
            '</form>' +
            '<div class="login-sep">¿Tu taller aún no usa ATELIER?</div>' +
            '<button type="button" class="btn ghost-dark block" id="btn-registro">Solicitar acceso para mi taller</button>' +
          '</div>' +
          '<div class="by">Desarrollado por<strong>cls&lt;/&gt;code</strong></div>' +
        '</section>' +
      '</div>';

    const form = A.$('#form-login', raiz);
    const error = A.$('#login-error', raiz);
    const mostrarError = (t) => { error.textContent = t; error.hidden = false; };

    A.$('#ver-pass', raiz).addEventListener('click', (e) => {
      const campo = A.$('#contrasena', raiz);
      const oculto = campo.type === 'password';
      campo.type = oculto ? 'text' : 'password';
      e.target.textContent = oculto ? 'Ocultar' : 'Mostrar';
    });

    A.$('#olvido', raiz).addEventListener('click', () => A.aviso('Recuperar contraseña',
      'Todavía no hay recuperación automática. Si eres mecánico, pide al dueño del taller que restablezca tu contraseña desde Configuración → Equipo. Si eres el dueño, comunícate con el equipo de CLSCODE.'));
    A.$('#btn-ayuda', raiz).addEventListener('click', () => A.aviso('¿Necesitas ayuda?',
      'Escríbenos a través del equipo de CLSCODE que te entregó ATELIER. Ten a la mano el nombre de tu taller y el correo con el que ingresas.'));

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      error.hidden = true;
      const usuario = A.$('#usuario', raiz).value.trim();
      const contrasena = A.$('#contrasena', raiz).value;
      if (!usuario || !contrasena) { mostrarError('Escribe tu correo y tu contraseña.'); return; }
      const btn = A.$('#btn-entrar', raiz);
      btn.disabled = true;
      try {
        const r = await A.api('POST', '/api/auth/login', { usuario, contrasena }, { sinToken: true, sinRedireccion: true });
        A.session.guardar(r.token, A.$('#recordar', raiz).checked);
        A.estado.perfil = null;
        location.hash = '#/panel';
      } catch (err) {
        mostrarError(A.mensajeDe(err));
        btn.disabled = false;
      }
    });

    A.$('#btn-registro', raiz).addEventListener('click', () => A.formModal({
      titulo: 'Crear la cuenta de mi taller',
      descripcion: 'Quedarás como dueño del taller. Después podrás crear las cuentas de tus mecánicos.',
      enviar: 'Crear cuenta',
      campos: [
        { nombre: 'nombreTaller', etiqueta: 'Nombre del taller', requerido: true, max: 120, ancho: 'completo' },
        { nombre: 'nit', etiqueta: 'NIT', max: 30 },
        { nombre: 'telefono', etiqueta: 'Teléfono', max: 30 },
        { nombre: 'direccion', etiqueta: 'Dirección', max: 160, ancho: 'completo' },
        { nombre: 'nombreCompleto', etiqueta: 'Tu nombre completo', requerido: true, max: 120, ancho: 'completo' },
        { nombre: 'usuario', etiqueta: 'Correo electrónico', requerido: true, max: 100, ancho: 'completo', placeholder: 'correo@tutaller.com', autocomplete: 'username' },
        { nombre: 'contrasena', etiqueta: 'Contraseña', tipo: 'password', requerido: true, max: 72, ancho: 'completo', ayuda: 'Mínimo 8 caracteres.', autocomplete: 'new-password' }
      ],
      onSubmit: async (v) => {
        const r = await A.api('POST', '/api/auth/register', {
          nombreTaller: v.nombreTaller, nit: v.nit || null, direccion: v.direccion || null, telefono: v.telefono || null,
          nombreCompleto: v.nombreCompleto, usuario: v.usuario, contrasena: v.contrasena
        }, { sinToken: true, sinRedireccion: true });
        A.session.guardar(r.token, true);
        A.estado.perfil = null;
        location.hash = '#/panel';
      }
    }));
  };
})();
