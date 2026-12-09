import { firebaseConfig } from './firebase-config.js';

const MARKETS = [
  { key: 'BIM', label: 'BİM' },
  { key: 'SOK', label: 'ŞOK' },
  { key: 'A101', label: 'A101' },
  { key: 'MIGROS', label: 'Migros' },
  { key: 'METRO', label: 'Metro' },
  { key: 'FURPA', label: 'Furpa' },
  { key: 'MUGI', label: 'Mugi' }
];

const EQUIP_LABELS = {
  PISIRMESIZ: 'Pişirmesiz',
  KETTLE: 'Kettle',
  MIKRODALGA_ORTAK_MUTFAK: 'Mikrodalga'
};

const CAT_LABELS = {
  YEMEK: 'Yemek',
  KAHVALTI: 'Kahvaltı',
  KEK_TATLI: 'Kek & Tatlı',
  ATISTIRMALIK: 'Atıştırmalık'
};

const EXACT_PHOTOS = {
  seed_01: '/img/recipe_seed_01.webp',
  seed_02: '/img/recipe_seed_02.webp',
  seed_04: '/img/food_wrap_durum.jpg',
  seed_05: '/img/food_oats_bowl.jpg',
  seed_06: '/img/food_tuna_salad.jpg',
  seed_07: '/img/recipe_seed_07.webp',
  seed_08: '/img/recipe_seed_08.webp',
  seed_12: '/img/food_noodle_soup.jpg',
  seed_13: '/img/recipe_seed_13.webp',
  seed_14: '/img/recipe_seed_14.webp',
  seed_15: '/img/recipe_seed_15.webp',
  seed_16: '/img/food_breakfast_simit.jpg',
  seed_19: '/img/recipe_seed_19.webp',
  seed_20: '/img/recipe_seed_20.webp',
  seed_24: '/img/food_cake_dessert.jpg',
  seed_25: '/img/recipe_seed_25.webp',
  seed_26: '/img/recipe_seed_26.webp',
  seed_27: '/img/recipe_seed_27.webp',
  seed_31: '/img/recipe_seed_31.webp',
  seed_36: '/img/food_icecream_shake.jpg',
  seed_37: '/img/recipe_seed_37.webp',
  seed_38: '/img/recipe_seed_38.webp'
};

const PHOTO_PROFILES = [
  { src: '/img/recipe_seed_01.webp', cat: 'KAHVALTI', kw: ['yulaf lapa', 'muzlu yulaf', 'sut kase'], ings: ['yulaf ezmesi', 'muz', 'tarcin', 'bal', 'sut', 'yulafli biskuvi'] },
  { src: '/img/recipe_seed_02.webp', cat: 'YEMEK', kw: ['ton balikli nohut', 'nohut salata'], ings: ['konserve ton baligi', 'haslanmis nohut', 'limon suyu', 'zeytinyagi'] },
  { src: '/img/recipe_seed_07.webp', cat: 'YEMEK', kw: ['kuskus', 'yogurt salata', 'kisir'], ings: ['kuskus', 'yogurt', 'haslanmis misir', 'salatalik', 'ince bulgur'] },
  { src: '/img/recipe_seed_08.webp', cat: 'YEMEK', kw: ['mercimek', 'piyaz durum', 'cig kofte'], ings: ['lavas', 'haslanmis mercimek', 'domates', 'nar eksisi', 'hazir cig kofte'] },
  { src: '/img/recipe_seed_13.webp', cat: 'KEK_TATLI', kw: ['kupa', 'puding', 'brownie', 'sicak kakaolu'], ings: ['kakao', 'sut', 'puding tozu', 'muz', 'yulaf ezmesi', 'bitter cikolata'] },
  { src: '/img/recipe_seed_14.webp', cat: 'YEMEK', kw: ['fasulye', 'piyaz'], ings: ['haslanmis fasulye', 'domates', 'yesil biber', 'limon suyu'] },
  { src: '/img/recipe_seed_15.webp', cat: 'YEMEK', kw: ['suzme yogurt', 'hindi fume'], ings: ['suzme yogurt', 'hindi fume', 'salatalik', 'ceviz ici'] },
  { src: '/img/recipe_seed_19.webp', cat: 'YEMEK', kw: ['nohutlu', 'sicak kase', 'salcali'], ings: ['haslanmis nohut', 'salca', 'beyaz peynir'] },
  { src: '/img/recipe_seed_20.webp', cat: 'ATISTIRMALIK', kw: ['enerji kase', 'elma', 'badem', 'tahin', 'pekmez'], ings: ['yogurt', 'elma', 'cig badem', 'kuru uzum', 'tahin', 'pekmez'] },
  { src: '/img/recipe_seed_25.webp', cat: 'KEK_TATLI', kw: ['tiramisu', 'kedi dili'], ings: ['kedi dili biskuvi', 'labne', 'krem santi', 'granul kahve', 'kakao'] },
  { src: '/img/recipe_seed_26.webp', cat: 'KEK_TATLI', kw: ['cilek', 'cheesecake', 'dondurma sandvic'], ings: ['cilek', 'cilekli dondurma', 'yulafli biskuvi', 'labne', 'petibor biskuvi'] },
  { src: '/img/recipe_seed_27.webp', cat: 'KEK_TATLI', kw: ['tepsi kek', 'findikli', 'protein bar', 'enerji top'], ings: ['findik kremasi', 'sutlu cikolata', 'bitter cikolata', 'fistik ezmesi', 'hurma'] },
  { src: '/img/recipe_seed_31.webp', cat: 'YEMEK', kw: ['ziyafet', 'sofra', 'meze', 'tortilla'], ings: ['kasar peyniri', 'beyaz peynir', 'hindi fume', 'lavas', 'tortilla cips'] },
  { src: '/img/recipe_seed_37.webp', cat: 'YEMEK', kw: ['acili noodle', 'domatesli noodle'], ings: ['hazir noodle', 'domates', 'yesil biber'] },
  { src: '/img/recipe_seed_38.webp', cat: 'KAHVALTI', kw: ['ekonomik kahvalti', 'sebzeli', 'simit'], ings: ['simit', 'domates', 'salatalik', 'yesil biber', 'beyaz peynir', 'ayran'] },
  { src: '/img/food_oats_bowl.jpg', cat: 'KAHVALTI', kw: ['gece yulaf', 'chia', 'fistik ezmeli'], ings: ['yulaf ezmesi', 'fistik ezmesi', 'chia tohumu', 'yogurt', 'bal', 'tam bugday ekmek'] },
  { src: '/img/food_wrap_durum.jpg', cat: 'YEMEK', kw: ['durum', 'lavas', 'kasarli', 'ayran'], ings: ['lavas', 'lor peyniri', 'kasar peyniri', 'marul', 'ayran'] },
  { src: '/img/food_noodle_soup.jpg', cat: 'YEMEK', kw: ['noodle', 'corba', 'kruton'], ings: ['hazir noodle', 'hazir corba', 'haslanmis misir', 'kasar peyniri'] },
  { src: '/img/food_breakfast_simit.jpg', cat: 'KAHVALTI', kw: ['simit', 'labne', 'zeytin'], ings: ['simit', 'labne', 'zeytin', 'domates'] },
  { src: '/img/food_cake_dessert.jpg', cat: 'KEK_TATLI', kw: ['mozaik', 'pasta', 'dogum gunu'], ings: ['petibor biskuvi', 'tereyagi', 'bitter cikolata', 'ceviz ici'] },
  { src: '/img/food_icecream_shake.jpg', cat: 'ATISTIRMALIK', kw: ['milkshake', 'shake', 'dondurma', 'affogato', 'kahve'], ings: ['kakaolu dondurma', 'vanilyali dondurma', 'granul kahve', 'sut', 'muz'] },
  { src: '/img/food_tuna_salad.jpg', cat: 'YEMEK', kw: ['sandvic', 'ton balikli'], ings: ['tam bugday ekmek', 'konserve ton baligi', 'haslanmis misir', 'marul'] }
];

const REPORT_REASONS = [
  'Uygunsuz veya hakaret içeren dil',
  'Spam, reklam veya alakasız içerik',
  'Yanıltıcı veya yurt kurallarına aykırı içerik',
  'Kötü niyetli veya rahatsız edici davranış'
];

// ==================== STATE ====================
const state = {
  tab: 'home',
  discoverTab: 'pantry',
  recipes: [],
  communityRecipes: [],
  prices: [],
  priceMap: new Map(),
  favorites: new Set(JSON.parse(localStorage.getItem('bdd_favs') || '[]')),
  shoppingList: JSON.parse(localStorage.getItem('bdd_basket') || '[]'),
  blockedAuthors: new Set(JSON.parse(localStorage.getItem('bdd_blocked') || '[]')),
  hiddenContent: new Set(JSON.parse(localStorage.getItem('bdd_hidden') || '[]')),
  theme: localStorage.getItem('bdd_theme') || 'dark',
  query: '',
  category: null,
  equipment: null,
  onlySporcu: false,
  maxBudget: null,
  pantrySelected: new Set(),
  pantryQuery: '',
  basketMarket: 'EN_UCUZ',
  // Detail state
  activeRecipeId: null,
  detailPortions: 1,
  detailMarket: 'EN_UCUZ',
  detailComments: [],
  // Voice Guide
  speakingStepIdx: -1,
  // Share Draft
  sharePhotoBase64: '',
  // Firebase Auth
  fbReady: false,
  fbAuth: null,
  fbDb: null,
  fbMod: null,
  currentUser: null,
  userWarning: null
};

// ==================== HELPERS ====================
function foldTr(str) {
  return (str || '')
    .replace(/İ/g, 'i').replace(/I/g, 'i').replace(/ı/g, 'i')
    .replace(/Ğ/g, 'g').replace(/ğ/g, 'g')
    .replace(/Ü/g, 'u').replace(/ü/g, 'u')
    .replace(/Ş/g, 's').replace(/ş/g, 's')
    .replace(/Ö/g, 'o').replace(/ö/g, 'o')
    .replace(/Ç/g, 'c').replace(/ç/g, 'c')
    .toLowerCase().trim();
}

function formatTl(v) {
  return Number(v || 0).toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' ₺';
}

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add('hidden'), 2800);
}

function saveLocalState() {
  localStorage.setItem('bdd_favs', JSON.stringify([...state.favorites]));
  localStorage.setItem('bdd_basket', JSON.stringify(state.shoppingList));
  localStorage.setItem('bdd_blocked', JSON.stringify([...state.blockedAuthors]));
  localStorage.setItem('bdd_hidden', JSON.stringify([...state.hiddenContent]));
}

function applyTheme(mode) {
  state.theme = mode;
  localStorage.setItem('bdd_theme', mode);
  document.body.classList.toggle('dark', mode === 'dark');
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute('content', mode === 'dark' ? '#0D1538' : '#F6F7FB');
}

// ==================== PHOTO MATCHING ====================
function resolveRecipePhoto(recipe) {
  if (recipe.photoBase64 && recipe.photoBase64.length > 50) {
    return recipe.photoBase64.startsWith('data:')
      ? recipe.photoBase64
      : `data:image/jpeg;base64,${recipe.photoBase64}`;
  }
  if (EXACT_PHOTOS[recipe.id]) return EXACT_PHOTOS[recipe.id];
  return matchPhotoByContent(recipe.title, (recipe.ingredients || []).map((i) => i.name), recipe.category);
}

function matchPhotoByContent(title, ingNames, category) {
  const nt = foldTr(title);
  const nis = (ingNames || []).map((n) => foldTr(n));
  let best = PHOTO_PROFILES[0];
  let bestScore = -1;
  for (const p of PHOTO_PROFILES) {
    let score = p.cat === category ? 2 : 0;
    for (const kw of p.kw) if (nt.includes(kw)) score += 5;
    for (const pi of p.ings) {
      if (nis.some((ni) => ni === pi || (ni.length >= 3 && (pi.includes(ni) || ni.includes(pi))))) {
        score += 4;
      }
    }
    if (score > bestScore) {
      bestScore = score;
      best = p;
    }
  }
  return best.src;
}

// ==================== 7-MARKET COST ENGINE ====================
function convertAmountToBase(amount, unit, priceEntry) {
  const u = foldTr(unit);
  const pu = foldTr(priceEntry.unit);
  if (u === pu) return amount;
  if (pu === 'g') {
    if (u === 'kg') return amount * 1000;
    if (u === 'yk') return amount * 15;
    if (u === 'tk') return amount * 5;
    if (u === 'su bardagi' || u === 'sb') return amount * 180;
    if (u === 'tutam') return 2;
  }
  if (pu === 'ml') {
    if (u === 'l' || u === 'lt') return amount * 1000;
    if (u === 'yk') return amount * 15;
    if (u === 'tk') return amount * 5;
    if (u === 'su bardagi' || u === 'sb') return amount * 200;
  }
  return amount;
}

function calculateRecipeCost(recipe, scale = 1) {
  const byMarket = {};
  for (const m of MARKETS) byMarket[m.key] = 0;
  let mixTotal = 0;
  const lines = [];

  for (const ing of recipe.ingredients || []) {
    const scaledAmt = (Number(ing.amount) || 0) * scale;
    const p = state.priceMap.get(foldTr(ing.name));
    if (!p) {
      lines.push({ ing, scaledAmt, priceEntry: null, neededPackages: 1, cheapestMarket: null, checkoutByMarket: {} });
      continue;
    }
    const baseAmt = convertAmountToBase(scaledAmt, ing.unit, p);
    const pkgUnits = p.packageUnits > 0 ? p.packageUnits : 1;
    const neededPackages = Math.max(1, Math.ceil(baseAmt / pkgUnits));
    const checkoutByMarket = {};
    let bestKey = 'BIM';
    let bestCost = Infinity;

    for (const m of MARKETS) {
      const offer = p.offers && p.offers[m.key];
      const pkgPrice = offer ? offer.packagePriceTl : (p.bimPackagePriceTl || p.unitPriceTl * pkgUnits);
      const lineCheckout = Math.round(pkgPrice * neededPackages * 100) / 100;
      checkoutByMarket[m.key] = lineCheckout;
      byMarket[m.key] = Math.round((byMarket[m.key] + lineCheckout) * 100) / 100;
      if (lineCheckout < bestCost) {
        bestCost = lineCheckout;
        bestKey = m.key;
      }
    }
    mixTotal = Math.round((mixTotal + bestCost) * 100) / 100;
    lines.push({
      ing,
      scaledAmt,
      priceEntry: p,
      neededPackages,
      cheapestMarket: bestKey,
      bestCheckout: bestCost,
      checkoutByMarket
    });
  }

  let cheapestMarket = 'BIM';
  let cheapestSingle = Infinity;
  for (const m of MARKETS) {
    if (byMarket[m.key] < cheapestSingle) {
      cheapestSingle = byMarket[m.key];
      cheapestMarket = m.key;
    }
  }
  return { byMarket, mixTotal, cheapestMarket, cheapestSingle, lines };
}

function marketLabel(key) {
  if (key === 'EN_UCUZ') return 'En Ucuz Karma';
  return (MARKETS.find((m) => m.key === key) || {}).label || key;
}

function allRecipes() {
  const combined = [...state.communityRecipes, ...state.recipes];
  return combined.filter((r) => !state.hiddenContent.has(r.id) && (!r.authorUid || !state.blockedAuthors.has(r.authorUid)));
}

// ==================== FIREBASE INIT ====================
async function initFirebase() {
  if (!firebaseConfig.apiKey || !firebaseConfig.appId) return;
  try {
    const appMod = await import('https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js');
    const authMod = await import('https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js');
    const fsMod = await import('https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js');

    const fbApp = appMod.initializeApp(firebaseConfig);
    state.fbAuth = authMod.getAuth(fbApp);
    state.fbDb = fsMod.getFirestore(fbApp);
    state.fbMod = { authMod, fsMod };
    state.fbReady = true;

    authMod.onAuthStateChanged(state.fbAuth, async (user) => {
      if (user && !user.isAnonymous && user.email) {
        const banReason = await checkEmailBanned(user.email);
        if (banReason) {
          await authMod.signOut(state.fbAuth);
          state.currentUser = null;
          showToast(`E-posta engellendi: ${banReason}`);
          render();
          return;
        }
        state.currentUser = {
          uid: user.uid,
          email: user.email,
          displayName: user.displayName || user.email.split('@')[0]
        };
        await fetchMyWarning(user.uid);
      } else {
        state.currentUser = null;
        state.userWarning = null;
      }
      render();
    });

    await fetchCommunityRecipes();
  } catch (err) {
    console.warn('Firebase Web init skipped:', err);
  }
}

async function checkEmailBanned(email) {
  if (!state.fbReady) return null;
  try {
    const { doc, getDoc } = state.fbMod.fsMod;
    const snap = await getDoc(doc(state.fbDb, 'banned_emails', email.trim().toLowerCase()));
    return snap.exists() ? (snap.data().reason || 'Topluluk kuralları ihlali') : null;
  } catch { return null; }
}

async function fetchMyWarning(uid) {
  if (!state.fbReady || !uid) return;
  try {
    const { doc, getDoc } = state.fbMod.fsMod;
    const snap = await getDoc(doc(state.fbDb, 'user_warnings', uid));
    if (snap.exists() && (snap.data().warningCount || 0) > 0) {
      state.userWarning = snap.data();
    } else {
      state.userWarning = null;
    }
  } catch { state.userWarning = null; }
}

async function fetchCommunityRecipes() {
  if (!state.fbReady) return;
  try {
    const { collection, query, orderBy, limit, getDocs } = state.fbMod.fsMod;
    const q = query(collection(state.fbDb, 'recipes'), orderBy('createdAt', 'desc'), limit(40));
    const snap = await getDocs(q);
    state.communityRecipes = snap.docs.map((d) => {
      const data = d.data();
      return {
        id: `community_${d.id}`,
        title: data.title || 'Topluluk Tarifi',
        description: data.description || '',
        ingredients: data.ingredients || [],
        steps: data.steps || [],
        equipment: data.equipment || 'PISIRMESIZ',
        category: data.category || 'YEMEK',
        portions: Math.max(1, Number(data.portions) || 1),
        prepMinutes: Math.max(1, Number(data.prepMinutes) || 5),
        proteinGrams: Number(data.proteinGrams) || 0,
        kcal: Number(data.kcal) || 0,
        isSporcu: Boolean(data.isSporcu || (data.proteinGrams || 0) >= 20),
        source: 'COMMUNITY',
        authorName: data.authorName || 'KYK Öğrencisi',
        authorUid: data.authorUid || '',
        photoBase64: data.photoBase64 || '',
        createdAt: data.createdAt || Date.now()
      };
    });
    render();
  } catch (err) {
    console.warn('fetchCommunityRecipes:', err);
  }
}

async function fetchRecipeComments(recipeId) {
  if (!state.fbReady) {
    state.detailComments = [];
    return;
  }
  try {
    const { collection, query, where, getDocs } = state.fbMod.fsMod;
    const q = query(collection(state.fbDb, 'recipe_comments'), where('recipeId', '==', recipeId));
    const snap = await getDocs(q);
    state.detailComments = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .filter((c) => !state.hiddenContent.has(c.id) && (!c.authorUid || !state.blockedAuthors.has(c.authorUid)))
      .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  } catch {
    state.detailComments = [];
  }
}

// ==================== VOICE GUIDE (iOS Safari + Chrome) ====================
function speakTurkish(text) {
  if (!('speechSynthesis' in window)) {
    showToast('Tarayıcı sesli okuma desteklemiyor.');
    return;
  }
  window.speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(text);
  u.lang = 'tr-TR';
  u.rate = 0.98;
  window.speechSynthesis.speak(u);
}

function stopSpeech() {
  if ('speechSynthesis' in window) window.speechSynthesis.cancel();
  state.speakingStepIdx = -1;
}

// ==================== IMAGE COMPRESSION (640x420 Base64) ====================
function compressImageFileToBase64(file) {
  return new Promise((resolve) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const W = 640, H = 420;
        const canvas = document.createElement('canvas');
        canvas.width = W; canvas.height = H;
        const ctx = canvas.getContext('2d');
        const scale = Math.max(W / img.width, H / img.height);
        const sw = img.width * scale, sh = img.height * scale;
        ctx.drawImage(img, (W - sw) / 2, (H - sh) / 2, sw, sh);
        let q = 0.74;
        let dataUrl = canvas.toDataURL('image/jpeg', q);
        while (dataUrl.length > 96000 && q > 0.35) {
          q -= 0.1;
          dataUrl = canvas.toDataURL('image/jpeg', q);
        }
        resolve(dataUrl.split(',')[1] || '');
      };
      img.onerror = () => resolve('');
      img.src = reader.result;
    };
    reader.onerror = () => resolve('');
    reader.readAsDataURL(file);
  });
}

// ==================== RENDERERS ====================
function render() {
  const main = document.getElementById('main-view');
  document.querySelectorAll('.nav-item').forEach((b) => {
    b.classList.toggle('active', b.dataset.tab === state.tab && !state.activeRecipeId);
  });

  if (state.activeRecipeId) {
    renderDetail(main);
    return;
  }
  if (state.tab === 'home') renderHome(main);
  else if (state.tab === 'discover') renderDiscover(main);
  else if (state.tab === 'share') renderShare(main);
  else if (state.tab === 'favorites') renderFavorites(main);
  else renderProfile(main);
}

function renderRecipeCardHtml(r) {
  const cost = calculateRecipeCost(r, 1);
  const img = resolveRecipePhoto(r);
  const fav = state.favorites.has(r.id);
  const mLabel = marketLabel(cost.cheapestMarket);
  return `
    <article class="recipe-card" data-open-recipe="${esc(r.id)}">
      <div class="recipe-img-wrap">
        <img src="${esc(img)}" alt="${esc(r.title)}" loading="lazy" />
        <div class="img-overlay"></div>
        <span class="tag-tl">${esc(EQUIP_LABELS[r.equipment] || 'Pişirmesiz')}</span>
        <button class="fav-fab" data-fav="${esc(r.id)}" aria-label="Favori">${fav ? '❤️' : '🤍'}</button>
        <span class="tag-bl">${r.prepMinutes} dk • ${r.kcal} kcal</span>
        ${r.isSporcu || r.proteinGrams >= 20 ? `<span class="tag-br">💪 ${r.proteinGrams}g</span>` : ''}
      </div>
      <div class="recipe-body">
        <h3 class="recipe-title">${esc(r.title)}</h3>
        <div class="recipe-meta">${esc(CAT_LABELS[r.category] || 'Yemek')} • ⏱ ${r.prepMinutes} dk • 🔥 ${r.proteinGrams}g protein</div>
        ${r.description ? `<p class="recipe-desc">${esc(r.description)}</p>` : ''}
        <div class="recipe-footer">
          <div>
            <div class="price-main">${formatTl(cost.cheapestSingle)}</div>
            <div class="price-sub">Net Kasa Tutarı • ${esc(mLabel)} ★</div>
          </div>
          <button class="pill-btn soft" data-voice-preview="${esc(r.id)}">🎧 Sesli Rehber</button>
        </div>
      </div>
    </article>
  `;
}

function renderHome(main) {
  const list = allRecipes().filter((r) => {
    if (state.category && r.category !== state.category) return false;
    if (state.equipment && r.equipment !== state.equipment) return false;
    if (state.onlySporcu && !(r.isSporcu || r.proteinGrams >= 20)) return false;
    if (state.maxBudget) {
      const c = calculateRecipeCost(r, 1);
      if (c.cheapestSingle > state.maxBudget) return false;
    }
    if (state.query) {
      const q = foldTr(state.query);
      const hay = foldTr(`${r.title} ${r.description} ${(r.ingredients || []).map((i) => i.name).join(' ')}`);
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const user = state.currentUser;
  const initials = user ? user.displayName.slice(0, 2).toUpperCase() : '👤';
  const basketCount = state.shoppingList.filter((x) => !x.checked).length;

  main.innerHTML = `
    <header class="top-header">
      <div class="brand-row">
        <img src="/img/icon-512.png" class="brand-logo" alt="Logo" />
        <div>
          <h1 class="brand-title">Bugün de Doyduk</h1>
          <div class="brand-sub">${user ? `Merhaba ${esc(user.displayName)} • Yurt Dostu` : 'Pratik • Ekonomik • Yurt Dostu'}</div>
        </div>
      </div>
      <div class="header-actions">
        <button class="circle-btn" id="btn-go-basket" aria-label="Sepet">
          🛒${basketCount > 0 ? `<span class="badge-dot">${basketCount}</span>` : ''}
        </button>
        <button class="circle-btn primary" id="btn-go-profile" aria-label="Profil">${esc(initials)}</button>
      </div>
    </header>

    <div class="search-box">
      <span>🔍</span>
      <input id="home-search" type="search" value="${esc(state.query)}" placeholder="Tarif veya malzeme ara…" />
      ${state.query ? `<button class="icon-btn" id="btn-clear-search">✕</button>` : ''}
    </div>

    ${!state.query && !state.category && !state.equipment && !state.onlySporcu && !state.maxBudget ? `
      <section class="hero-card" style="background-image:url('/img/food_hero_banner.jpg')">
        <div>
          <h2 class="hero-title">Bugün ne yiyeceğiz?</h2>
          <p class="hero-sub">42 yurt dostu tarif • 7 market gerçek kasa tutarı ve sesli mutfak rehberi</p>
        </div>
        <div class="hero-actions">
          <button class="pill-btn accent" id="btn-budget-modal">Bütçeme Göre ₺</button>
          <button class="pill-btn" id="btn-go-pantry" style="background:rgba(13,59,255,0.85);color:#fff;border-color:transparent">Elimdekiler</button>
        </div>
      </section>
    ` : `
      <div class="row-gap" style="margin-bottom:12px;flex-wrap:wrap">
        <button class="pill-btn soft" id="btn-budget-modal">₺ Bütçe${state.maxBudget ? `: ≤ ${state.maxBudget} ₺` : ''}</button>
        <button class="pill-btn" id="btn-reset-filters">✕ Filtreleri Temizle</button>
      </div>
    `}

    <div class="equip-grid">
      <button class="equip-tile ${state.equipment === 'KETTLE' ? 'active' : ''}" data-equip="KETTLE"><span class="equip-icon">☕</span>Kettle ile</button>
      <button class="equip-tile ${state.equipment === 'MIKRODALGA_ORTAK_MUTFAK' ? 'active' : ''}" data-equip="MIKRODALGA_ORTAK_MUTFAK"><span class="equip-icon">📡</span>Mikrodalga</button>
      <button class="equip-tile ${state.equipment === 'PISIRMESIZ' ? 'active' : ''}" data-equip="PISIRMESIZ"><span class="equip-icon">🍃</span>Ekipmansız</button>
      <button class="equip-tile ${state.onlySporcu ? 'active' : ''}" id="btn-sporcu"><span class="equip-icon">🏋️</span>Protein+</button>
    </div>

    <div class="cat-strip">
      <button class="cat-tab ${!state.category ? 'active' : ''}" data-cat="">Tümü</button>
      <button class="cat-tab ${state.category === 'YEMEK' ? 'active' : ''}" data-cat="YEMEK">Yemek</button>
      <button class="cat-tab ${state.category === 'KAHVALTI' ? 'active' : ''}" data-cat="KAHVALTI">Kahvaltı</button>
      <button class="cat-tab ${state.category === 'KEK_TATLI' ? 'active' : ''}" data-cat="KEK_TATLI">Kek & Tatlı</button>
      <button class="cat-tab ${state.category === 'ATISTIRMALIK' ? 'active' : ''}" data-cat="ATISTIRMALIK">Atıştırmalık</button>
    </div>

    <div class="section-head">
      <h2>Tarifler (${list.length})</h2>
      <span>7 Market Net Kasa</span>
    </div>

    <div class="recipe-list">
      ${list.length ? list.map(renderRecipeCardHtml).join('') : `<div class="card"><p style="margin:0;color:var(--text-muted)">Bu filtrelere uyan tarif bulunamadı.</p></div>`}
    </div>
  `;

  bindHomeEvents();
}

function bindHomeEvents() {
  document.getElementById('btn-go-basket')?.addEventListener('click', () => { state.tab = 'discover'; state.discoverTab = 'shopping'; render(); });
  document.getElementById('btn-go-profile')?.addEventListener('click', () => { state.tab = 'profile'; render(); });
  document.getElementById('btn-go-pantry')?.addEventListener('click', () => { state.tab = 'discover'; state.discoverTab = 'pantry'; render(); });
  document.getElementById('btn-budget-modal')?.addEventListener('click', openBudgetModal);
  document.getElementById('btn-reset-filters')?.addEventListener('click', () => {
    state.query = ''; state.category = null; state.equipment = null; state.onlySporcu = false; state.maxBudget = null;
    render();
  });
  document.getElementById('btn-clear-search')?.addEventListener('click', () => { state.query = ''; render(); });
  const searchEl = document.getElementById('home-search');
  searchEl?.addEventListener('input', (e) => {
    state.query = e.target.value;
    render();
    const next = document.getElementById('home-search');
    if (next) { next.focus(); next.setSelectionRange(next.value.length, next.value.length); }
  });
  document.querySelectorAll('[data-equip]').forEach((b) => {
    b.addEventListener('click', () => {
      state.equipment = state.equipment === b.dataset.equip ? null : b.dataset.equip;
      render();
    });
  });
  document.getElementById('btn-sporcu')?.addEventListener('click', () => { state.onlySporcu = !state.onlySporcu; render(); });
  document.querySelectorAll('[data-cat]').forEach((b) => {
    b.addEventListener('click', () => { state.category = b.dataset.cat || null; render(); });
  });
  bindRecipeCardClicks();
}

function bindRecipeCardClicks() {
  document.querySelectorAll('[data-fav]').forEach((b) => {
    b.addEventListener('click', (e) => {
      e.stopPropagation();
      const id = b.dataset.fav;
      if (state.favorites.has(id)) state.favorites.delete(id);
      else state.favorites.add(id);
      saveLocalState();
      render();
    });
  });
  document.querySelectorAll('[data-voice-preview]').forEach((b) => {
    b.addEventListener('click', (e) => {
      e.stopPropagation();
      const r = allRecipes().find((x) => x.id === b.dataset.voicePreview);
      if (r) openDetail(r.id, true);
    });
  });
  document.querySelectorAll('[data-open-recipe]').forEach((el) => {
    el.addEventListener('click', () => openDetail(el.dataset.openRecipe, false));
  });
}

async function openDetail(recipeId, startVoice = false) {
  const r = allRecipes().find((x) => x.id === recipeId);
  if (!r) return;
  stopSpeech();
  state.activeRecipeId = recipeId;
  state.detailPortions = r.portions || 1;
  state.detailMarket = 'EN_UCUZ';
  state.detailComments = [];
  window.scrollTo(0, 0);
  render();
  await fetchRecipeComments(recipeId);
  render();
  if (startVoice) startVoiceGuide(r);
}

function startVoiceGuide(r) {
  const text = `${r.title}. Malzemeler: ${(r.ingredients || []).map((i) => `${i.amount} ${i.unit} ${i.name}`).join(', ')}. Hazırlanışı: ${(r.steps || []).map((s, idx) => `${idx + 1}. adım: ${s}`).join(' ')}`;
  speakTurkish(text);
  showToast('Sesli mutfak rehberi okuyor…');
}

function renderDetail(main) {
  const r = allRecipes().find((x) => x.id === state.activeRecipeId);
  if (!r) { state.activeRecipeId = null; render(); return; }
  const scale = state.detailPortions / Math.max(1, r.portions || 1);
  const cost = calculateRecipeCost(r, scale);
  const activeTotal = state.detailMarket === 'EN_UCUZ' ? cost.mixTotal : (cost.byMarket[state.detailMarket] || 0);
  const fav = state.favorites.has(r.id);
  const img = resolveRecipePhoto(r);
  const sortedMarkets = [...MARKETS].sort((a, b) => (cost.byMarket[a.key] || 0) - (cost.byMarket[b.key] || 0));

  main.innerHTML = `
    <div class="row-between" style="margin-bottom:10px">
      <button class="pill-btn" id="btn-detail-back">← Geri</button>
      <div class="row-gap">
        ${r.source === 'COMMUNITY' ? `<button class="pill-btn" id="btn-report-recipe">🚩 Bildir</button>` : ''}
        <button class="pill-btn" id="btn-detail-fav">${fav ? '❤️ Kayıtlı' : '🤍 Kaydet'}</button>
      </div>
    </div>

    <div class="recipe-img-wrap" style="border-radius:22px;height:220px;margin-bottom:14px">
      <img src="${esc(img)}" alt="${esc(r.title)}" />
      <div class="img-overlay"></div>
      <span class="tag-tl">${esc(EQUIP_LABELS[r.equipment] || 'Pişirmesiz')} • ${esc(CAT_LABELS[r.category] || 'Yemek')}</span>
      <span class="tag-bl">⏱ ${r.prepMinutes} dk • 🔥 ${r.kcal} kcal • 💪 ${r.proteinGrams}g</span>
    </div>

    <h1 style="margin:0 0 6px;font-size:22px;font-weight:800">${esc(r.title)}</h1>
    ${r.description ? `<p style="margin:0 0 14px;color:var(--text-muted);font-size:14px;line-height:1.45">${esc(r.description)}</p>` : ''}

    <div class="card">
      <div class="row-between">
        <h3>Porsiyon Sayısı</h3>
        <div class="row-gap">
          <button class="circle-btn" id="btn-port-minus">−</button>
          <strong style="min-width:74px;text-align:center">${state.detailPortions} porsiyon</strong>
          <button class="circle-btn" id="btn-port-plus">+</button>
        </div>
      </div>
      <div class="row-gap">
        <button class="pill-btn primary btn-full" id="btn-voice-start">🎧 Sesli Rehberi Başlat</button>
        <button class="pill-btn" id="btn-voice-stop">⏹ Durdur</button>
      </div>
    </div>

    <div class="card">
      <h3>🏪 7 Market Karşılaştırması</h3>
      <div class="net-total-box">
        <div>
          <div style="font-size:13px;font-weight:700">Net Market Tutarı (${esc(marketLabel(state.detailMarket))})</div>
          <div style="font-size:11px;color:var(--text-muted)">Tam paket kasa toplamı • ${state.detailPortions} porsiyon</div>
        </div>
        <div class="net-val">${formatTl(activeTotal)}</div>
      </div>
      <div class="cat-strip" style="margin-bottom:0">
        <button class="cat-tab ${state.detailMarket === 'EN_UCUZ' ? 'active' : ''}" data-mkt="EN_UCUZ">En Ucuz</button>
        ${sortedMarkets.map((m) => `
          <button class="cat-tab ${state.detailMarket === m.key ? 'active' : ''}" data-mkt="${m.key}">
            ${m.label}${m.key === cost.cheapestMarket ? ' ★' : ''}
          </button>
        `).join('')}
      </div>
      <button class="pill-btn accent btn-full" id="btn-add-basket">🛒 Malzemeleri Alışveriş Listeme Ekle</button>
    </div>

    <div class="card">
      <h3>Malzemeler (${state.detailPortions} porsiyon)</h3>
      <div>
        ${cost.lines.map((ln) => {
          const mKey = state.detailMarket === 'EN_UCUZ' ? ln.cheapestMarket : state.detailMarket;
          const price = state.detailMarket === 'EN_UCUZ' ? ln.bestCheckout : (ln.checkoutByMarket[state.detailMarket] || 0);
          const brand = ln.priceEntry?.offers?.[mKey]?.brand || '';
          const pkg = ln.priceEntry?.packageLabel || '';
          const amtTxt = Number(ln.scaledAmt.toFixed(1)).toString().replace('.', ',');
          return `
            <div class="ing-row">
              <div class="ing-left">
                <strong>${esc(ln.ing.name)}</strong>
                <div style="font-size:12px;color:var(--text-muted)">
                  ${brand ? `<span class="brand-chip">${esc(brand)}</span>` : ''}${amtTxt} ${esc(ln.ing.unit)}
                </div>
              </div>
              <div class="ing-right">
                <strong style="color:var(--accent)">${ln.priceEntry ? formatTl(price) : '—'}</strong>
                <div style="font-size:11px;color:var(--text-muted)">
                  ${ln.neededPackages > 1 ? `${ln.neededPackages}× ` : ''}${esc(pkg)}${mKey ? ` • ${marketLabel(mKey)}` : ''}
                </div>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    </div>

    <div class="card">
      <h3>Adım Adım Hazırlanış</h3>
      <div>
        ${(r.steps || []).map((st, idx) => `
          <div class="step-row">
            <span class="step-num">${idx + 1}</span>
            <span style="font-size:14px;line-height:1.45">${esc(st)}</span>
          </div>
        `).join('')}
      </div>
    </div>

    <div class="card">
      <h3>💬 Yorumlar ve Puanlar (${state.detailComments.length})</h3>
      ${state.currentUser ? `
        <div class="field">
          <label>Puanın (1–10)</label>
          <select id="cmt-rating">
            ${[10,9,8,7,6,5,4,3,2,1].map((n) => `<option value="${n}">★ ${n} / 10</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label>Yorumun (en fazla 1000 karakter)</label>
          <textarea id="cmt-text" maxlength="1000" placeholder="Yurtta denedin mi? Kıvamı veya ipuçlarını paylaş…"></textarea>
        </div>
        <button class="pill-btn primary btn-full" id="btn-send-cmt">Yorum Gönder</button>
      ` : `
        <p style="margin:0;font-size:13px;color:var(--text-muted)">Yorum yazmak için Profil sekmesinden giriş yapabilirsin.</p>
      `}
      ${state.detailComments.map((c) => `
        <div class="ing-row" style="align-items:flex-start">
          <div class="ing-left" style="flex:1">
            <strong>${esc(c.authorName || 'Kullanıcı')} <span style="color:var(--accent);font-size:12px">★ ${c.rating}/10</span></strong>
            <span style="font-size:13px;line-height:1.4">${esc(c.text)}</span>
          </div>
          ${state.currentUser?.uid !== c.authorUid ? `<button class="icon-btn" data-report-cmt="${esc(c.id)}" data-cmt-author="${esc(c.authorUid || '')}" data-cmt-name="${esc(c.authorName || '')}" data-cmt-text="${esc((c.text || '').slice(0,80))}">🚩</button>` : ''}
        </div>
      `).join('')}
    </div>
  `;

  document.getElementById('btn-detail-back')?.addEventListener('click', () => { stopSpeech(); state.activeRecipeId = null; render(); });
  document.getElementById('btn-detail-fav')?.addEventListener('click', () => {
    if (state.favorites.has(r.id)) state.favorites.delete(r.id); else state.favorites.add(r.id);
    saveLocalState(); render();
  });
  document.getElementById('btn-port-minus')?.addEventListener('click', () => { if (state.detailPortions > 1) { state.detailPortions--; render(); } });
  document.getElementById('btn-port-plus')?.addEventListener('click', () => { if (state.detailPortions < 12) { state.detailPortions++; render(); } });
  document.getElementById('btn-voice-start')?.addEventListener('click', () => startVoiceGuide(r));
  document.getElementById('btn-voice-stop')?.addEventListener('click', () => { stopSpeech(); showToast('Sesli rehber durduruldu.'); });
  document.querySelectorAll('[data-mkt]').forEach((b) => {
    b.addEventListener('click', () => { state.detailMarket = b.dataset.mkt; render(); });
  });
  document.getElementById('btn-add-basket')?.addEventListener('click', () => {
    for (const ln of cost.lines) {
      const key = foldTr(ln.ing.name);
      const ex = state.shoppingList.find((x) => x.key === key);
      if (ex) { ex.amount = Math.round((ex.amount + ln.scaledAmt) * 10) / 10; ex.checked = false; }
      else state.shoppingList.push({ key, name: ln.ing.name, amount: Math.round(ln.scaledAmt * 10) / 10, unit: ln.ing.unit, checked: false });
    }
    saveLocalState();
    showToast(`${cost.lines.length} malzeme alışveriş listene eklendi!`);
  });
  document.getElementById('btn-send-cmt')?.addEventListener('click', async () => {
    const rating = Number(document.getElementById('cmt-rating').value) || 10;
    const text = document.getElementById('cmt-text').value.trim();
    if (text.length < 2) { showToast('En az 2 karakter yorum yaz.'); return; }
    if (!state.fbReady || !state.currentUser) return;
    try {
      const { collection, addDoc } = state.fbMod.fsMod;
      await addDoc(collection(state.fbDb, 'recipe_comments'), {
        recipeId: r.id,
        authorUid: state.currentUser.uid,
        authorName: state.currentUser.displayName,
        rating,
        text,
        createdAt: Date.now()
      });
      showToast('Yorumun yayınlandı!');
      await fetchRecipeComments(r.id);
      render();
    } catch (e) {
      showToast('Yorum gönderilemedi.');
    }
  });
  document.getElementById('btn-report-recipe')?.addEventListener('click', () => {
    openReportModal({ targetType: 'RECIPE', targetId: r.id, targetTitle: r.title, targetAuthorUid: r.authorUid || '', targetAuthorName: r.authorName || 'Kullanıcı' });
  });
  document.querySelectorAll('[data-report-cmt]').forEach((b) => {
    b.addEventListener('click', () => {
      openReportModal({ targetType: 'COMMENT', targetId: b.dataset.reportCmt, targetTitle: b.dataset.cmtText, targetAuthorUid: b.dataset.cmtAuthor, targetAuthorName: b.dataset.cmtName });
    });
  });
}

function renderDiscover(main) {
  const ingNames = state.prices.map((p) => p.name);
  const filteredIngs = state.pantryQuery
    ? ingNames.filter((n) => foldTr(n).includes(foldTr(state.pantryQuery)))
    : ingNames.slice(0, 24);

  const pantryMatches = state.pantrySelected.size === 0 ? [] : allRecipes().map((r) => {
    const rIngs = (r.ingredients || []).map((i) => foldTr(i.name));
    const hit = rIngs.filter((n) => state.pantrySelected.has(n)).length;
    const pct = rIngs.length ? Math.round((hit / rIngs.length) * 100) : 0;
    return { r, hit, pct };
  }).filter((x) => x.hit > 0).sort((a, b) => b.pct - a.pct || b.hit - a.hit);

  const commList = state.communityRecipes.filter(
    (r) => !state.hiddenContent.has(r.id) && (!r.authorUid || !state.blockedAuthors.has(r.authorUid))
  );

  // Basket totals
  const basketCost = calculateRecipeCost({ ingredients: state.shoppingList.filter((i) => !i.checked), portions: 1 }, 1);
  const activeBasketTl = state.basketMarket === 'EN_UCUZ' ? basketCost.mixTotal : (basketCost.byMarket[state.basketMarket] || 0);

  main.innerHTML = `
    <h1 style="margin:0 0 4px;font-size:22px;font-weight:800">Keşfet & Alışveriş</h1>
    <p style="margin:0 0 12px;font-size:12px;color:var(--text-muted)">Elindeki malzemeler • Topluluk tarifleri • 7 market sepeti</p>

    <div class="seg-switch">
      <button class="seg-btn ${state.discoverTab === 'pantry' ? 'active' : ''}" data-dtab="pantry">Elimdekiler</button>
      <button class="seg-btn ${state.discoverTab === 'community' ? 'active' : ''}" data-dtab="community">Topluluk (${commList.length})</button>
      <button class="seg-btn ${state.discoverTab === 'shopping' ? 'active' : ''}" data-dtab="shopping">Sepetim (${state.shoppingList.length})</button>
    </div>

    ${state.discoverTab === 'pantry' ? `
      <div class="card">
        <div class="row-between">
          <h3>🧊 Dolabında Neler Var?</h3>
          ${state.pantrySelected.size > 0 ? `<button class="icon-btn" id="btn-pantry-clear" style="font-size:12px;color:var(--accent)">Temizle (${state.pantrySelected.size})</button>` : ''}
        </div>
        <div class="search-box" style="margin:0">
          <span>🔍</span>
          <input id="pantry-search" value="${esc(state.pantryQuery)}" placeholder="Malzeme ara (yulaf, ton balığı, süt…)" />
        </div>
        <div class="chips-wrap">
          ${filteredIngs.map((n) => {
            const k = foldTr(n);
            const active = state.pantrySelected.has(k);
            return `<button class="chip ${active ? 'active' : ''}" data-ping="${esc(k)}">${esc(n)}${active ? ' ✓' : ''}</button>`;
          }).join('')}
        </div>
      </div>
      ${pantryMatches.length ? `
        <div class="section-head"><h2>Yapabileceğin Tarifler (${pantryMatches.length})</h2><span>Uyum %</span></div>
        <div class="recipe-list">
          ${pantryMatches.slice(0, 12).map(({ r, pct }) => `
            <div class="card" data-open-recipe="${esc(r.id)}" style="cursor:pointer;flex-direction:row;align-items:center;padding:12px">
              <img src="${esc(resolveRecipePhoto(r))}" style="width:74px;height:74px;border-radius:14px;object-fit:cover" />
              <div style="flex:1">
                <span class="brand-chip" style="background:var(--accent-soft);color:var(--accent)">%${pct} Eşleşme</span>
                <div style="font-weight:800;font-size:14px;margin-top:4px">${esc(r.title)}</div>
                <div style="font-size:12px;color:var(--text-muted)">${r.prepMinutes} dk • ${formatTl(calculateRecipeCost(r, 1).cheapestSingle)}</div>
              </div>
            </div>
          `).join('')}
        </div>
      ` : `<div class="card"><p style="margin:0;font-size:13px;color:var(--text-muted)">Yukarıdan elindeki malzemeleri seç, hemen yapabileceğin tarifleri uyum yüzdesine göre sıralayalım!</p></div>`}
    ` : ''}

    ${state.discoverTab === 'community' ? `
      <div class="row-between" style="margin-bottom:10px">
        <span style="font-size:12px;color:var(--text-muted)">Android ve iPhone kullanıcılarının ortak topluluğu</span>
        <button class="pill-btn soft" id="btn-refresh-comm">↻ Yenile</button>
      </div>
      <div class="recipe-list">
        ${commList.length ? commList.map(renderRecipeCardHtml).join('') : `
          <div class="card">
            <h3>Henüz topluluk tarifi görünmüyor</h3>
            <p style="margin:0;font-size:13px;color:var(--text-muted)">İlk pratik yurt tarifini sen paylaş; Android ve iPhone kullanan tüm öğrenciler görsün!</p>
            <button class="pill-btn primary btn-full" id="btn-comm-share">+ Tarif Paylaş</button>
          </div>
        `}
      </div>
    ` : ''}

    ${state.discoverTab === 'shopping' ? `
      ${state.shoppingList.length ? `
        <div class="card">
          <div class="net-total-box">
            <div>
              <div style="font-size:13px;font-weight:700">Sepet Net Tutarı (${esc(marketLabel(state.basketMarket))})</div>
              <div style="font-size:11px;color:var(--text-muted)">${state.shoppingList.filter((i) => !i.checked).length} alınacak ürün</div>
            </div>
            <div class="net-val">${formatTl(activeBasketTl)}</div>
          </div>
          <div class="cat-strip" style="margin:0">
            <button class="cat-tab ${state.basketMarket === 'EN_UCUZ' ? 'active' : ''}" data-bmkt="EN_UCUZ">En Ucuz</button>
            ${MARKETS.map((m) => `<button class="cat-tab ${state.basketMarket === m.key ? 'active' : ''}" data-bmkt="${m.key}">${m.label}${m.key === basketCost.cheapestMarket ? ' ★' : ''}</button>`).join('')}
          </div>
        </div>
        <div class="card">
          <div class="row-between">
            <h3>Alışveriş Listem</h3>
            <button class="icon-btn" id="btn-basket-clear" style="font-size:12px;color:var(--danger)">Tümünü Sil</button>
          </div>
          ${state.shoppingList.map((it, idx) => `
            <div class="ing-row">
              <label class="row-gap" style="cursor:pointer;flex:1">
                <input type="checkbox" data-bchk="${idx}" ${it.checked ? 'checked' : ''} />
                <span style="${it.checked ? 'text-decoration:line-through;opacity:0.55' : ''}"><strong>${esc(it.name)}</strong> (${it.amount} ${esc(it.unit)})</span>
              </label>
              <button class="icon-btn" data-bdel="${idx}">✕</button>
            </div>
          `).join('')}
        </div>
      ` : `<div class="card"><p style="margin:0;color:var(--text-muted)">Alışveriş listen boş. Herhangi bir tarifin detayından "Malzemeleri Alışveriş Listeme Ekle" butonuna bas!</p></div>`}
    ` : ''}
  `;

  document.querySelectorAll('[data-dtab]').forEach((b) => b.addEventListener('click', () => { state.discoverTab = b.dataset.dtab; render(); }));
  document.getElementById('pantry-search')?.addEventListener('input', (e) => {
    state.pantryQuery = e.target.value; render();
    const el = document.getElementById('pantry-search'); if (el) { el.focus(); el.setSelectionRange(el.value.length, el.value.length); }
  });
  document.getElementById('btn-pantry-clear')?.addEventListener('click', () => { state.pantrySelected.clear(); render(); });
  document.querySelectorAll('[data-ping]').forEach((b) => b.addEventListener('click', () => {
    const k = b.dataset.ping;
    if (state.pantrySelected.has(k)) state.pantrySelected.delete(k); else state.pantrySelected.add(k);
    render();
  }));
  document.getElementById('btn-refresh-comm')?.addEventListener('click', async () => { await fetchCommunityRecipes(); showToast('Topluluk tarifleri yenilendi.'); });
  document.getElementById('btn-comm-share')?.addEventListener('click', () => { state.tab = 'share'; render(); });
  document.querySelectorAll('[data-bmkt]').forEach((b) => b.addEventListener('click', () => { state.basketMarket = b.dataset.bmkt; render(); }));
  document.querySelectorAll('[data-bchk]').forEach((c) => c.addEventListener('change', () => { state.shoppingList[Number(c.dataset.bchk)].checked = c.checked; saveLocalState(); render(); }));
  document.querySelectorAll('[data-bdel]').forEach((b) => b.addEventListener('click', () => { state.shoppingList.splice(Number(b.dataset.bdel), 1); saveLocalState(); render(); }));
  document.getElementById('btn-basket-clear')?.addEventListener('click', () => { state.shoppingList = []; saveLocalState(); render(); });
  bindRecipeCardClicks();
}

function renderShare(main) {
  const previewSrc = state.sharePhotoBase64
    ? `data:image/jpeg;base64,${state.sharePhotoBase64}`
    : '/img/recipe_seed_31.webp';

  main.innerHTML = `
    <h1 style="margin:0 0 4px;font-size:22px;font-weight:800">Tarif Oluştur & Paylaş</h1>
    <p style="margin:0 0 14px;font-size:12px;color:var(--text-muted)">Kendi tabağının fotoğrafını ekle, Android & iPhone topluluğuyla anında paylaş!</p>

    <div class="card">
      <div class="recipe-img-wrap" style="border-radius:16px;height:164px">
        <img id="share-preview-img" src="${previewSrc}" alt="Kapak önizleme" />
        <div class="img-overlay"></div>
        <span class="tag-tl">${state.sharePhotoBase64 ? 'Kendi tabağının fotoğrafı' : 'Malzemelerden otomatik görsel'}</span>
        ${state.sharePhotoBase64 ? `<button class="fav-fab" id="btn-clear-share-photo" title="Kaldır">✕</button>` : ''}
      </div>

      <div class="row-gap">
        <label class="pill-btn soft btn-full" style="cursor:pointer">
          📷 Fotoğraf Çek / Galeri
          <input id="share-photo-input" type="file" accept="image/*" style="display:none" />
        </label>
      </div>

      <div class="field">
        <label>Tarif Başlığı *</label>
        <input id="sh-title" placeholder="Örn. Muzlu Fıstık Ezmeli Yulaf Kasesi" />
      </div>
      <div class="field">
        <label>Kısa Açıklama</label>
        <input id="sh-desc" placeholder="Yurtta 5 dakikada pratik ve doyurucu…" />
      </div>
      <div class="row-gap">
        <div class="field" style="flex:1">
          <label>Kategori</label>
          <select id="sh-cat">
            <option value="YEMEK">Yemek</option>
            <option value="KAHVALTI">Kahvaltı</option>
            <option value="KEK_TATLI">Kek & Tatlı</option>
            <option value="ATISTIRMALIK">Atıştırmalık</option>
          </select>
        </div>
        <div class="field" style="flex:1">
          <label>Ekipman</label>
          <select id="sh-equip">
            <option value="PISIRMESIZ">Pişirmesiz</option>
            <option value="KETTLE">Kettle</option>
            <option value="MIKRODALGA_ORTAK_MUTFAK">Mikrodalga</option>
          </select>
        </div>
      </div>
      <div class="row-gap">
        <div class="field" style="flex:1"><label>Porsiyon</label><input id="sh-portions" type="number" value="1" min="1" max="12" /></div>
        <div class="field" style="flex:1"><label>Süre (dk)</label><input id="sh-mins" type="number" value="5" min="1" max="120" /></div>
      </div>
      <div class="field">
        <label>Malzemeler (Her satıra: Malzeme, Miktar, Birim) *</label>
        <textarea id="sh-ings" placeholder="Yulaf ezmesi, 60, g&#10;Muz, 1, adet&#10;Süt, 200, ml"></textarea>
      </div>
      <div class="field">
        <label>Hazırlanış Adımları (Her satır 1 adım) *</label>
        <textarea id="sh-steps" placeholder="Yulaf ve sütü kaseye alın.&#10;Muzu dilimleyip ekleyin."></textarea>
      </div>

      <button class="pill-btn primary btn-full" id="btn-publish-recipe">🚀 Toplulukta Yayınla</button>
    </div>
  `;

  document.getElementById('btn-clear-share-photo')?.addEventListener('click', () => { state.sharePhotoBase64 = ''; render(); });
  document.getElementById('share-photo-input')?.addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    showToast('Fotoğraf hazırlanıyor…');
    const b64 = await compressImageFileToBase64(file);
    if (b64) { state.sharePhotoBase64 = b64; showToast('Kendi tabağının fotoğrafı eklendi!'); render(); }
    else showToast('Fotoğraf işlenemedi.');
  });

  const updateLivePreview = () => {
    if (state.sharePhotoBase64) return;
    const title = document.getElementById('sh-title')?.value || '';
    const cat = document.getElementById('sh-cat')?.value || 'YEMEK';
    const ings = (document.getElementById('sh-ings')?.value || '').split('\n').map((l) => l.split(',')[0].trim()).filter(Boolean);
    const imgEl = document.getElementById('share-preview-img');
    if (imgEl) imgEl.src = matchPhotoByContent(title, ings, cat);
  };
  document.getElementById('sh-title')?.addEventListener('input', updateLivePreview);
  document.getElementById('sh-ings')?.addEventListener('input', updateLivePreview);
  document.getElementById('sh-cat')?.addEventListener('change', updateLivePreview);

  document.getElementById('btn-publish-recipe')?.addEventListener('click', async () => {
    const title = document.getElementById('sh-title').value.trim();
    const desc = document.getElementById('sh-desc').value.trim();
    const category = document.getElementById('sh-cat').value;
    const equipment = document.getElementById('sh-equip').value;
    const portions = Math.max(1, Number(document.getElementById('sh-portions').value) || 1);
    const prepMinutes = Math.max(1, Number(document.getElementById('sh-mins').value) || 5);
    const ingredients = document.getElementById('sh-ings').value.split('\n').map((l) => {
      const [name, amt, unit] = l.split(',').map((x) => (x || '').trim());
      if (!name) return null;
      return { name, amount: Number(amt) || 1, unit: unit || 'adet' };
    }).filter(Boolean);
    const steps = document.getElementById('sh-steps').value.split('\n').map((s) => s.trim()).filter(Boolean);

    if (title.length < 3) { showToast('Tarif başlığı en az 3 karakter olmalı.'); return; }
    if (!ingredients.length || !steps.length) { showToast('En az 1 malzeme ve 1 adım ekle.'); return; }

    if (!state.fbReady) {
      showToast('Bulut bağlantısı yapılandırılınca yayınlanacak.');
      return;
    }
    try {
      const { signInAnonymously } = state.fbMod.authMod;
      const { collection, addDoc } = state.fbMod.fsMod;
      let user = state.fbAuth.currentUser;
      if (!user) user = (await signInAnonymously(state.fbAuth)).user;
      const payload = {
        title,
        description: desc,
        ingredients,
        steps,
        equipment,
        category,
        portions,
        prepMinutes,
        proteinGrams: 15,
        kcal: 380,
        isSporcu: false,
        authorName: state.currentUser?.displayName || 'KYK Öğrencisi',
        authorUid: user.uid,
        createdAt: Date.now()
      };
      if (state.sharePhotoBase64) payload.photoBase64 = state.sharePhotoBase64;
      await addDoc(collection(state.fbDb, 'recipes'), payload);
      state.sharePhotoBase64 = '';
      showToast('Tarifin tüm Android & iPhone topluluğuyla paylaşıldı! 🎉');
      await fetchCommunityRecipes();
      state.tab = 'discover';
      state.discoverTab = 'community';
      render();
    } catch (err) {
      showToast('Tarif gönderilemedi. Bağlantını kontrol et.');
    }
  });
}

function renderFavorites(main) {
  const favs = allRecipes().filter((r) => state.favorites.has(r.id));
  main.innerHTML = `
    <h1 style="margin:0 0 4px;font-size:22px;font-weight:800">Favorilerim (${favs.length})</h1>
    <p style="margin:0 0 14px;font-size:12px;color:var(--text-muted)">Kaydettiğin yurt tarifleri burada anında elinin altında</p>
    <div class="recipe-list">
      ${favs.length ? favs.map(renderRecipeCardHtml).join('') : `<div class="card"><p style="margin:0;color:var(--text-muted)">Henüz favori tarifin yok. Beğendiğin tariflerdeki ❤️ kalp ikonuna dokun!</p></div>`}
    </div>
  `;
  bindRecipeCardClicks();
}

function renderProfile(main) {
  const user = state.currentUser;
  main.innerHTML = `
    <h1 style="margin:0 0 4px;font-size:22px;font-weight:800">Hesap & Profil</h1>
    <p style="margin:0 0 14px;font-size:12px;color:var(--text-muted)">Bugün de Doyduk • iOS/Web PWA v0.9.0</p>

    ${state.userWarning ? `
      <div class="alert-box danger" style="margin-bottom:14px">
        ⚠️ <strong>Topluluk Uyarısı (${state.userWarning.warningCount}/3):</strong> ${esc(state.userWarning.lastReason)}. Tekrarında hesabın kalıcı engellenebilir.
      </div>
    ` : ''}

    ${user ? `
      <div class="card">
        <div class="row-between">
          <div>
            <h3 style="font-size:18px">${esc(user.displayName)}</h3>
            <div style="font-size:12px;color:var(--text-muted)">${esc(user.email)}</div>
          </div>
          <button class="pill-btn" id="btn-signout">Çıkış</button>
        </div>
        <button class="pill-btn danger btn-full" id="btn-delete-account">🗑️ Hesabımı Kalıcı Olarak Sil</button>
      </div>
    ` : `
      <div class="card">
        <h3>E-posta ile Katıl / Giriş Yap</h3>
        <div class="field"><label>E-posta</label><input id="auth-email" type="email" placeholder="ornek@gmail.com" /></div>
        <div class="field"><label>Şifre (en az 6 karakter)</label><input id="auth-pass" type="password" placeholder="••••••" /></div>
        <div class="field"><label>Ad Soyad (yeni kayıt için)</label><input id="auth-name" placeholder="Adın Soyadın" /></div>
        <div class="row-gap">
          <button class="pill-btn primary" style="flex:1;justify-content:center" id="btn-login">Giriş Yap</button>
          <button class="pill-btn accent" style="flex:1;justify-content:center" id="btn-register">Kayıt Ol</button>
        </div>
      </div>
    `}

    <div class="card">
      <h3>🎨 Görünüm & Tema</h3>
      <div class="row-gap">
        <button class="pill-btn ${state.theme === 'light' ? 'primary' : ''}" style="flex:1;justify-content:center" data-set-theme="light">☀️ Açık</button>
        <button class="pill-btn ${state.theme === 'dark' ? 'primary' : ''}" style="flex:1;justify-content:center" data-set-theme="dark">🌙 Koyu</button>
      </div>
    </div>

    <div class="card">
      <h3>📱 iPhone'a Uygulama Gibi Kur</h3>
      <p style="margin:0;font-size:13px;color:var(--text-muted);line-height:1.45">
        Safari tarayıcısında alt menüdeki <strong>Paylaş (⬆️)</strong> simgesine dokunup <strong>"Ana Ekrana Ekle"</strong> dediğinde Bugün de Doyduk ana ekranında tam ekran uygulama olarak çalışır!
      </p>
    </div>

    <div class="card">
      <h3>📧 Geliştirici & Gizlilik</h3>
      <p style="margin:0;font-size:12px;color:var(--text-muted);line-height:1.45">
        Eren Çakır • ecakir04@gmail.com<br/>
        © 2026 Bugün de Doyduk. Tüm Hakları Saklıdır.
      </p>
      <div class="row-gap">
        <a class="pill-btn soft" style="flex:1;justify-content:center;text-decoration:none" href="https://github.com/erencakir404/bugun-de-doyduk/blob/main/PRIVACY_POLICY.md" target="_blank">Gizlilik</a>
        <a class="pill-btn soft" style="flex:1;justify-content:center;text-decoration:none" href="https://github.com/erencakir404/bugun-de-doyduk/blob/main/TERMS_AND_COPYRIGHT.md" target="_blank">Telif</a>
      </div>
    </div>
  `;

  document.querySelectorAll('[data-set-theme]').forEach((b) => b.addEventListener('click', () => { applyTheme(b.dataset.setTheme); render(); }));

  document.getElementById('btn-login')?.addEventListener('click', async () => {
    const email = document.getElementById('auth-email').value.trim();
    const pass = document.getElementById('auth-pass').value;
    if (!state.fbReady) { showToast('Bulut bağlantısı hazır değil.'); return; }
    const ban = await checkEmailBanned(email);
    if (ban) { showToast(`E-posta engellendi: ${ban}`); return; }
    try {
      await state.fbMod.authMod.signInWithEmailAndPassword(state.fbAuth, email, pass);
      showToast('Giriş yapıldı!');
    } catch { showToast('E-posta veya şifre hatalı.'); }
  });

  document.getElementById('btn-register')?.addEventListener('click', async () => {
    const email = document.getElementById('auth-email').value.trim();
    const pass = document.getElementById('auth-pass').value;
    const name = document.getElementById('auth-name').value.trim() || email.split('@')[0];
    if (!email.includes('@') || pass.length < 6) { showToast('Geçerli e-posta ve en az 6 karakter şifre gir.'); return; }
    if (!state.fbReady) { showToast('Bulut bağlantısı hazır değil.'); return; }
    const ban = await checkEmailBanned(email);
    if (ban) { showToast(`Bu e-posta engellendi: ${ban}`); return; }
    try {
      const cred = await state.fbMod.authMod.createUserWithEmailAndPassword(state.fbAuth, email, pass);
      await state.fbMod.authMod.updateProfile(cred.user, { displayName: name });
      const { doc, setDoc } = state.fbMod.fsMod;
      await setDoc(doc(state.fbDb, 'users', cred.user.uid), {
        email: email.toLowerCase(),
        displayName: name,
        username: foldTr(name).replace(/\s+/g, '_').slice(0, 30) || 'kullanici',
        university: '',
        bio: '',
        avatarColorIndex: 0,
        createdAt: Date.now()
      });
      showToast(`Hoş geldin ${name}! Hesabın oluşturuldu.`);
    } catch (e) {
      showToast(e.code === 'auth/email-already-in-use' ? 'Bu e-posta zaten kayıtlı, Giriş Yap dene.' : 'Kayıt tamamlanamadı.');
    }
  });

  document.getElementById('btn-signout')?.addEventListener('click', async () => {
    if (state.fbReady) await state.fbMod.authMod.signOut(state.fbAuth);
    showToast('Çıkış yapıldı.');
  });

  document.getElementById('btn-delete-account')?.addEventListener('click', async () => {
    if (!confirm('Hesabın ve profil verilerin kalıcı olarak silinecek. Onaylıyor musun?')) return;
    if (!state.fbReady || !state.fbAuth.currentUser) return;
    try {
      const u = state.fbAuth.currentUser;
      const { doc, deleteDoc } = state.fbMod.fsMod;
      try { await deleteDoc(doc(state.fbDb, 'users', u.uid)); } catch {}
      await u.delete();
      showToast('Hesabın kalıcı olarak silindi.');
    } catch {
      showToast('Güvenlik için önce çıkış yapıp tekrar giriş yaparak hesabını silebilirsin.');
    }
  });
}

// ==================== MODALS ====================
function openBudgetModal() {
  const root = document.getElementById('modal-root');
  root.classList.remove('hidden');
  root.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between"><h3>Bütçene Göre Seç</h3><button class="icon-btn" id="m-close">✕</button></div>
      ${[null, 50, 100, 300, 500, 1000].map((v) => `
        <button class="pill-btn ${state.maxBudget === v ? 'primary' : ''} btn-full" data-set-b="${v ?? ''}">
          ${v ? `≤ ${v} ₺ Net Kasa Tutarı` : 'Tümü (Bütçe Sınırı Yok)'}
        </button>
      `).join('')}
    </div>
  `;
  root.querySelector('#m-close').onclick = () => root.classList.add('hidden');
  root.querySelectorAll('[data-set-b]').forEach((b) => b.onclick = () => {
    state.maxBudget = b.dataset.setB ? Number(b.dataset.setB) : null;
    root.classList.add('hidden');
    render();
  });
}

function openReportModal(target) {
  const root = document.getElementById('modal-root');
  root.classList.remove('hidden');
  root.innerHTML = `
    <div class="modal-sheet">
      <div class="row-between"><h3>🚩 İçeriği Bildir</h3><button class="icon-btn" id="m-close">✕</button></div>
      <p style="margin:0;font-size:12px;color:var(--text-muted)">${esc(target.targetTitle)} (${esc(target.targetAuthorName)})</p>
      <div class="field">
        <label>Şikayet Nedeni</label>
        <select id="rep-reason">${REPORT_REASONS.map((r) => `<option value="${esc(r)}">${esc(r)}</option>`).join('')}</select>
      </div>
      <label class="row-gap" style="font-size:13px"><input type="checkbox" id="rep-block" /> Bu kullanıcıyı benim için engelle</label>
      <button class="pill-btn danger btn-full" id="rep-submit">Şikayet Et & Gizle</button>
    </div>
  `;
  root.querySelector('#m-close').onclick = () => root.classList.add('hidden');
  root.querySelector('#rep-submit').onclick = async () => {
    const reason = root.querySelector('#rep-reason').value;
    const block = root.querySelector('#rep-block').checked;
    state.hiddenContent.add(target.targetId);
    if (block && target.targetAuthorUid) state.blockedAuthors.add(target.targetAuthorUid);
    saveLocalState();
    root.classList.add('hidden');
    if (state.fbReady) {
      try {
        const { signInAnonymously } = state.fbMod.authMod;
        const { collection, addDoc } = state.fbMod.fsMod;
        let u = state.fbAuth.currentUser;
        if (!u) u = (await signInAnonymously(state.fbAuth)).user;
        await addDoc(collection(state.fbDb, 'content_reports'), {
          ...target,
          reason,
          reporterUid: u.uid,
          status: 'OPEN',
          createdAt: Date.now()
        });
      } catch {}
    }
    showToast('Bildirimin moderasyona iletildi ve içerik gizlendi.');
    if (target.targetType === 'RECIPE') state.activeRecipeId = null;
    else state.detailComments = state.detailComments.filter((c) => c.id !== target.targetId);
    render();
  };
}

// ==================== BOOT ====================
async function boot() {
  applyTheme(state.theme);

  // iOS Safari install tip
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone;
  if (isIos && !isStandalone && !localStorage.getItem('bdd_ios_dismissed')) {
    document.getElementById('ios-install-banner')?.classList.remove('hidden');
    document.getElementById('ios-banner-close')?.addEventListener('click', () => {
      document.getElementById('ios-install-banner')?.classList.add('hidden');
      localStorage.setItem('bdd_ios_dismissed', '1');
    });
  }

  document.querySelectorAll('.nav-item').forEach((b) => {
    b.addEventListener('click', () => {
      stopSpeech();
      state.activeRecipeId = null;
      state.tab = b.dataset.tab;
      window.scrollTo(0, 0);
      render();
    });
  });

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }

  const [recipesRes, pricesRes] = await Promise.all([
    fetch('/data/recipes.json').then((r) => r.json()),
    fetch('/data/prices.json').then((r) => r.json())
  ]);
  state.recipes = recipesRes;
  state.prices = pricesRes;
  state.priceMap = new Map(pricesRes.map((p) => [foldTr(p.name), p]));
  render();
  initFirebase();
}

boot();
