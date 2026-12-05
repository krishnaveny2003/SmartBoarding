const DATABASE_NAME = 'stayhub-registration-drafts';
const STORE_NAME = 'drafts';
const DRAFT_KEY = 'owner';
const DRAFT_TTL_MS = 24 * 60 * 60 * 1000;

const openDatabase = () => new Promise((resolve, reject) => {
  if (!globalThis.indexedDB) {
    reject(new Error('This browser cannot securely preserve registration documents during checkout.'));
    return;
  }

  const request = globalThis.indexedDB.open(DATABASE_NAME, 1);
  request.onupgradeneeded = () => {
    request.result.createObjectStore(STORE_NAME);
  };
  request.onsuccess = () => resolve(request.result);
  request.onerror = () => reject(request.error || new Error('Unable to access registration document storage.'));
});

export const saveOwnerRegistrationDraft = async (draft) => {
  const database = await openDatabase();
  try {
    await new Promise((resolve, reject) => {
      const transaction = database.transaction(STORE_NAME, 'readwrite');
      transaction.objectStore(STORE_NAME).put({
        ...draft,
        expiresAt: Date.now() + DRAFT_TTL_MS,
      }, DRAFT_KEY);
      transaction.oncomplete = resolve;
      transaction.onerror = () => reject(transaction.error || new Error('Unable to save registration documents.'));
      transaction.onabort = () => reject(transaction.error || new Error('Unable to save registration documents.'));
    });
  } finally {
    database.close();
  }
};

export const loadOwnerRegistrationDraft = async () => {
  const database = await openDatabase();
  try {
    const draft = await new Promise((resolve, reject) => {
      const transaction = database.transaction(STORE_NAME, 'readonly');
      const request = transaction.objectStore(STORE_NAME).get(DRAFT_KEY);
      request.onsuccess = () => resolve(request.result || null);
      request.onerror = () => reject(request.error || new Error('Unable to restore registration documents.'));
    });

    if (!draft || draft.expiresAt <= Date.now()) {
      await deleteOwnerRegistrationDraftFromDatabase(database);
      return null;
    }
    return draft;
  } finally {
    database.close();
  }
};

const deleteOwnerRegistrationDraftFromDatabase = (database) => new Promise((resolve, reject) => {
  const transaction = database.transaction(STORE_NAME, 'readwrite');
  transaction.objectStore(STORE_NAME).delete(DRAFT_KEY);
  transaction.oncomplete = resolve;
  transaction.onerror = () => reject(transaction.error || new Error('Unable to remove registration documents.'));
  transaction.onabort = () => reject(transaction.error || new Error('Unable to remove registration documents.'));
});

export const clearOwnerRegistrationDraft = async () => {
  const database = await openDatabase();
  try {
    await deleteOwnerRegistrationDraftFromDatabase(database);
  } finally {
    database.close();
  }
};
