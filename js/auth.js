document.addEventListener('DOMContentLoaded', () => {
  const loginForm = document.getElementById('loginForm');
  const signupForm = document.getElementById('signupForm');
  const loginMsg = document.getElementById('loginMsg');
  const signupMsg = document.getElementById('signupMsg');

  const showMessage = (element, message, type = 'success') => {
    if (!element) return;
    element.textContent = message;
    element.className = `msg show ${type}`;
  };

  const submitForm = async (form, endpoint, messageElement) => {
    const button = form.querySelector('[type="submit"]');
    button.disabled = true;
    try {
      const response = await fetch(`api/${endpoint}`, {
        method: 'POST',
        body: new FormData(form),
      });
      const result = await response.json();
      if (!response.ok || !result.success) {
        throw new Error(result.message || 'The request could not be completed.');
      }

      if (endpoint === 'login') {
        window.location.href = 'dashboard.html';
      } else {
        showMessage(messageElement, 'Account created successfully. Redirecting to login...');
        setTimeout(() => window.location.href = 'login.html', 700);
      }
    } catch (error) {
      showMessage(messageElement, error.message || 'Unable to reach the library right now. Please try again.', 'error');
    } finally {
      button.disabled = false;
    }
  };

  if (loginForm) {
    loginForm.addEventListener('submit', (event) => {
      event.preventDefault();
      const rollNumber = document.getElementById('rollNumber').value.trim();
      const password = document.getElementById('password').value;
      if (!rollNumber || !password) {
        showMessage(loginMsg, 'Please fill in all fields.', 'error');
        return;
      }
      submitForm(loginForm, 'login', loginMsg);
    });
  }

  if (signupForm) {
    signupForm.addEventListener('submit', (event) => {
      event.preventDefault();
      const fullName = document.getElementById('fullName').value.trim();
      const rollNumber = document.getElementById('rollNumber').value.trim();
      const email = document.getElementById('email').value.trim();
      const password = document.getElementById('password').value;

      if (!fullName || !rollNumber || !email || !password) {
        showMessage(signupMsg, 'Please complete all required fields.', 'error');
      } else if (fullName.length < 2) {
        showMessage(signupMsg, 'Full name must be at least 2 characters long.', 'error');
      } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        showMessage(signupMsg, 'Please enter a valid email address.', 'error');
      } else if (password.length < 6) {
        showMessage(signupMsg, 'Password must be at least 6 characters long.', 'error');
      } else {
        submitForm(signupForm, 'signup', signupMsg);
      }
    });
  }

  document.querySelectorAll('.toggle-pw').forEach((button) => {
    button.addEventListener('click', () => {
      const input = document.getElementById(button.dataset.target);
      if (!input) return;
      input.type = input.type === 'password' ? 'text' : 'password';
      button.textContent = input.type === 'password' ? 'Show' : 'Hide';
    });
  });
});
