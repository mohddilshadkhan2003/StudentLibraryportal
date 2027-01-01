document.addEventListener('DOMContentLoaded', async () => {
  const catalogGrid = document.getElementById('catalogGrid');
  const categoryList = document.getElementById('categoryList');
  const chipRow = document.getElementById('chipRow');
  const searchInput = document.getElementById('searchInput');
  const resultsCount = document.getElementById('resultsCount');
  const loanList = document.getElementById('loanList');
  const toastContainer = document.getElementById('toastContainer');
  let books = [];
  let loans = [];
  let selectedCategory = '';
  let csrfToken = '';

  const showToast = (message, type = 'success') => {
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    toastContainer.appendChild(toast);
    requestAnimationFrame(() => toast.classList.add('show'));
    setTimeout(() => {
      toast.classList.remove('show');
      setTimeout(() => toast.remove(), 260);
    }, 2800);
  };

  const request = async (path, options) => {
    const requestOptions = { ...options };
    if (requestOptions.method === 'POST' && csrfToken) {
      requestOptions.headers = { ...requestOptions.headers, 'X-CSRF-Token': csrfToken };
    }
    const response = await fetch(path, requestOptions);
    const data = await response.json();
    if (!response.ok) throw new Error(data.message || 'The request could not be completed.');
    return data;
  };

  const setText = (id, value) => {
    const element = document.getElementById(id);
    if (element) element.textContent = value;
  };

  const refreshData = async () => {
    [books, loans] = await Promise.all([
      request('api/books'),
      request('api/loans'),
    ]);
    renderStats();
    renderLoans();
    buildCategoryFilters();
    applyFilters();
  };

  const renderStats = () => {
    const available = books.filter((book) => book.availableCopies > 0).length;
    const categories = new Set(books.map((book) => book.category)).size;
    const dueSoon = loans.filter((loan) => {
      if (!loan.dueDate) return false;
      const days = (new Date(`${loan.dueDate}T00:00:00`) - new Date(new Date().toDateString())) / 86400000;
      return days >= 0 && days <= 3;
    }).length;

    setText('statTotal', books.length);
    setText('statAvailable', available);
    setText('statCategories', categories);
    setText('countAll', books.length);
    setText('overviewAvailable', available);
    setText('overviewBorrowed', loans.length);
    setText('statBorrowed', loans.length);
    setText('statDueSoon', dueSoon);
    setText('overviewCategories', categories);
  };

  const renderLoans = () => {
    loanList.replaceChildren();
    if (!loans.length) {
      const empty = document.createElement('li');
      empty.className = 'loan-empty';
      empty.textContent = 'No active loans. Find your next read below.';
      loanList.appendChild(empty);
      return;
    }

    loans.forEach((loan) => {
      const item = document.createElement('li');
      item.className = 'loan-item';
      const details = document.createElement('div');
      details.className = 'loan-details';
      const title = document.createElement('strong');
      title.textContent = loan.title;
      const due = document.createElement('small');
      const days = loan.dueDate
        ? Math.ceil((new Date(`${loan.dueDate}T00:00:00`) - new Date(new Date().toDateString())) / 86400000)
        : null;
      due.textContent = !loan.dueDate ? 'No due date' : days < 0
        ? `Overdue by ${Math.abs(days)} day${Math.abs(days) === 1 ? '' : 's'}`
        : `Due ${loan.dueDate}`;
      if (days !== null && days < 0) due.className = 'overdue';
      details.append(title, due);

      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'return-btn';
      button.textContent = 'Return';
      button.addEventListener('click', () => returnBook(loan.id, button));
      item.append(details, button);
      loanList.appendChild(item);
    });
  };

  const buildCategoryFilters = () => {
    const categories = [...new Set(books.map((book) => book.category))].sort();
    categoryList.replaceChildren();
    chipRow.replaceChildren();

    const addCategory = (category, label, count) => {
      const item = document.createElement('li');
      item.className = 'cat-item';
      const categoryButton = document.createElement('button');
      categoryButton.type = 'button';
      categoryButton.className = `cat-button${selectedCategory === category ? ' active' : ''}`;
      categoryButton.setAttribute('aria-pressed', String(selectedCategory === category));
      const itemLabel = document.createElement('span');
      itemLabel.textContent = label;
      const badge = document.createElement('span');
      badge.className = 'count';
      badge.textContent = count;
      categoryButton.append(itemLabel, badge);
      categoryButton.addEventListener('click', () => selectCategory(category));
      item.appendChild(categoryButton);
      categoryList.appendChild(item);

      const chip = document.createElement('button');
      chip.type = 'button';
      chip.className = `chip${selectedCategory === category ? ' active' : ''}`;
      chip.textContent = label;
      chip.addEventListener('click', () => selectCategory(category));
      chipRow.appendChild(chip);
    };

    addCategory('', 'All titles', books.length);
    categories.forEach((category) => {
      addCategory(category, category, books.filter((book) => book.category === category).length);
    });
  };

  const selectCategory = (category) => {
    selectedCategory = category;
    buildCategoryFilters();
    applyFilters();
  };

  const renderBooks = (filteredBooks) => {
    catalogGrid.replaceChildren();
    if (!filteredBooks.length) {
      const empty = document.createElement('div');
      empty.className = 'empty-catalog';
      empty.textContent = 'No books match your search. Try another title, author, or category.';
      catalogGrid.appendChild(empty);
      resultsCount.textContent = '0 results';
      return;
    }

    filteredBooks.forEach((book) => {
      const card = document.createElement('article');
      card.className = 'book-card';
      const cover = document.createElement('div');
      cover.className = 'book-cover';
      const coverTitle = document.createElement('span');
      coverTitle.className = 'cover-text';
      coverTitle.textContent = book.title;
      const coverCategory = document.createElement('span');
      coverCategory.className = 'cover-badge';
      coverCategory.textContent = book.category;
      cover.append(coverTitle, coverCategory);

      const body = document.createElement('div');
      body.className = 'book-body';
      const top = document.createElement('div');
      top.className = 'book-top';
      const title = document.createElement('h3');
      title.className = 'book-title';
      title.textContent = book.title;
      const tag = document.createElement('span');
      tag.className = 'tag';
      tag.textContent = book.category;
      top.append(title, tag);

      const author = document.createElement('div');
      author.className = 'book-meta';
      author.append('By ');
      const authorName = document.createElement('strong');
      authorName.textContent = book.author;
      author.appendChild(authorName);

      const footer = document.createElement('div');
      footer.className = 'book-footer';
      const stock = document.createElement('span');
      stock.className = `stock${book.availableCopies === 0 ? ' out' : book.availableCopies <= 2 ? ' low' : ''}`;
      stock.textContent = book.availableCopies === 0 ? 'Out of stock' : `${book.availableCopies} available`;
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'borrow-btn';
      button.textContent = book.availableCopies === 0 ? 'Unavailable' : 'Borrow';
      button.disabled = book.availableCopies === 0;
      button.addEventListener('click', () => borrowBook(book.id, button));
      footer.append(stock, button);
      body.append(top, author, footer);
      card.append(cover, body);
      catalogGrid.appendChild(card);
    });
    resultsCount.textContent = `${filteredBooks.length} result${filteredBooks.length === 1 ? '' : 's'}`;
  };

  const applyFilters = () => {
    const query = searchInput.value.trim().toLowerCase();
    renderBooks(books.filter((book) => {
      const matchesCategory = !selectedCategory || book.category === selectedCategory;
      const matchesQuery = !query || [book.title, book.author, book.category].join(' ').toLowerCase().includes(query);
      return matchesCategory && matchesQuery;
    }));
  };

  const borrowBook = async (bookId, button) => {
    button.disabled = true;
    try {
      const body = new URLSearchParams({ bookId });
      const result = await request('api/borrow', { method: 'POST', body });
      showToast(result.message);
      await refreshData();
    } catch (error) {
      showToast(error.message, 'error');
      button.disabled = false;
    }
  };

  const returnBook = async (loanId, button) => {
    button.disabled = true;
    try {
      const body = new URLSearchParams({ loanId });
      const result = await request('api/return', { method: 'POST', body });
      showToast(result.message);
      await refreshData();
    } catch (error) {
      showToast(error.message, 'error');
      button.disabled = false;
    }
  };

  document.getElementById('logoutBtn').addEventListener('click', async () => {
    try {
      await request('api/logout', { method: 'POST' });
      window.location.href = 'login.html';
    } catch (error) {
      showToast(error.message, 'error');
    }
  });
  searchInput.addEventListener('input', applyFilters);

  try {
    const session = await request('api/session');
    csrfToken = session.csrfToken;
    const user = session.user;
    const firstName = user.fullName.split(' ')[0] || 'Student';
    const initials = user.fullName.trim().split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
    setText('welcomeName', firstName);
    setText('welcomeRoll', user.rollNumber);
    setText('dashGreeting', `Welcome back, ${firstName}`);
    setText('avatarInitial', initials || 'S');
    setText('profileInitial', initials || 'S');
    setText('profileName', user.fullName);
    setText('profileEmail', user.email);
    await refreshData();
  } catch (error) {
    window.location.href = 'login.html';
  }
});
