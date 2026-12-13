// Firestore + Google sign-in for Recipe Repo.
// Exposes the same small database interface the app already uses
// (collection().onSnapshot, collection().doc().set/delete, doc().set/onSnapshot),
// so the rest of the app doesn't care where the data lives.
// The Firebase SDK is loaded from gstatic.com on the website. The Android app bundles the same
// version from npm instead (scripts/build-native.mjs), so keep these as full literal URLs, and when
// changing the version here, change "firebase" in package.json to match: the build checks they agree.
const NATIVE = !!globalThis.Capacitor?.isNativePlatform?.();

// Firestore error codes mapped onto the codes the app already handles.
const toAppError = (e) => ({
  code: e?.code === "permission-denied" ? "denied"
      : e?.code === "resource-exhausted" ? "quota_exceeded"
      : e?.code === "invalid-argument" ? "bad_data"
      : "unavailable",
  message: e?.message || String(e),
});

export async function connect(config) {
  const [{ initializeApp }, auth, fs] = await Promise.all([
    import("https://www.gstatic.com/firebasejs/12.19.0/firebase-app.js"),
    import("https://www.gstatic.com/firebasejs/12.19.0/firebase-auth.js"),
    import("https://www.gstatic.com/firebasejs/12.19.0/firebase-firestore.js"),
  ]);

  const app = initializeApp(config);
  // Inside the app there are no pop-ups or redirects; sign-in goes through Android's own Google account picker.
  const authApi = NATIVE
    ? auth.initializeAuth(app, { persistence: auth.indexedDBLocalPersistence })
    : auth.getAuth(app);

  // Keep a copy of the data on the phone so the app opens and works offline.
  let store;
  try {
    store = fs.initializeFirestore(app, {
      localCache: fs.persistentLocalCache({ tabManager: fs.persistentMultipleTabManager() }),
    });
  } catch {
    store = fs.getFirestore(app);
  }

  const wrapDoc = (s) => ({ id: s.id, exists: s.exists(), data: () => s.data(), metadata: s.metadata });

  const docRef = (path) => {
    const ref = fs.doc(store, path);
    return {
      id: ref.id,
      path,
      get: async () => wrapDoc(await fs.getDoc(ref)),
      set: (data) => fs.setDoc(ref, data).catch((e) => { throw toAppError(e); }),
      delete: () => fs.deleteDoc(ref).catch((e) => { throw toAppError(e); }),
      onSnapshot: (next, onError) =>
        fs.onSnapshot(ref, (s) => next(wrapDoc(s)), (e) => onError && onError(toAppError(e))),
    };
  };

  const db = {
    doc: docRef,
    collection: (path) => ({
      doc: (id) => docRef(`${path}/${id}`),
      onSnapshot: (next, onError) =>
        fs.onSnapshot(
          fs.collection(store, path),
          (s) => next({
            docs: s.docs.map((d) => ({ id: d.id, exists: true, data: () => d.data() })),
            size: s.size,
            empty: s.empty,
            metadata: s.metadata,
          }),
          (e) => onError && onError(toAppError(e))
        ),
    }),
  };

  const provider = new auth.GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });

  // Finish a redirect sign-in if one was started on a previous load.
  if (!NATIVE) auth.getRedirectResult(authApi).catch(() => {});

  // Android: the native plugin shows the account picker and hands back a Google ID token,
  // which signs in to the same Firebase project the website uses.
  const nativeAuth = NATIVE ? globalThis.Capacitor.Plugins.FirebaseAuthentication : null;

  return {
    db,
    onUser: (fn) => auth.onAuthStateChanged(authApi, fn),
    async signIn() {
      if (nativeAuth) {
        let res;
        try {
          res = await nativeAuth.signInWithGoogle({ skipNativeAuth: true });
        } catch (e) {
          if (/cancel/i.test(e?.message || e?.code || "")) return;   // closed the account picker
          throw e;
        }
        const idToken = res?.credential?.idToken;
        if (!idToken) throw new Error("Google sign-in returned no ID token");
        await auth.signInWithCredential(authApi, auth.GoogleAuthProvider.credential(idToken));
        return;
      }
      try {
        await auth.signInWithPopup(authApi, provider);
      } catch (e) {
        if (e.code === "auth/popup-blocked" || e.code === "auth/operation-not-supported-in-this-environment") {
          return auth.signInWithRedirect(authApi, provider);
        }
        if (e.code === "auth/popup-closed-by-user" || e.code === "auth/cancelled-popup-request") return;
        throw e;
      }
    },
    async signOut() {
      // Also forget the Google account on the phone, so "Use a different account" shows the picker again.
      if (nativeAuth) await nativeAuth.signOut().catch(() => {});
      return auth.signOut(authApi);
    },
  };
}
