import { useEffect, useMemo, useState } from 'react'
import { ArrowDownUp, Check, CircleHelp, LayoutGrid, LoaderCircle, Minus, Plus, Search, Settings2, ShoppingBag, Sparkles, Store, Trash2 } from 'lucide-react'

const API = 'http://localhost:8080/api'
const money = (value) => `${Number(value || 0).toFixed(2).replace('.', ',')} zł`

async function api(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    headers: { 'Content-Type': 'application/json', ...options.headers },
    ...options,
  })
  if (!response.ok) {
    let message = 'Nie udało się wykonać operacji.'
    try {
      const body = await response.json()
      message = body.detail || body.message || message
    } catch { /* odpowiedź nie zawiera JSON */ }
    throw new Error(message)
  }
  return response.status === 204 ? null : response.json()
}

export default function App() {
  const [products, setProducts] = useState([])
  const [shops, setShops] = useState([])
  const [offers, setOffers] = useState([])
  const [cart, setCart] = useState({})
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('Wszystkie')
  const [tab, setTab] = useState('shop')
  const [result, setResult] = useState(null)
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(true)
  const [optimizing, setOptimizing] = useState(false)
  const [error, setError] = useState('')

  const refresh = async () => {
    const [nextProducts, nextShops, nextOffers] = await Promise.all([
      api('/products'), api('/shops'), api('/offers'),
    ])
    setProducts(nextProducts)
    setShops(nextShops)
    setOffers(nextOffers)
  }

  useEffect(() => {
    refresh().catch((e) => setError(e.message)).finally(() => setLoading(false))
  }, [])

  const categories = useMemo(() => ['Wszystkie', ...new Set(products.map((p) => p.category).sort())], [products])
  const filtered = useMemo(() => products.filter((p) =>
    (category === 'Wszystkie' || p.category === category)
      && `${p.name} ${p.barcode} ${p.category}`.toLowerCase().includes(query.toLowerCase())), [products, query, category])
  const cartItems = products.filter((p) => cart[p.id] > 0)
  const cartCount = Object.values(cart).reduce((sum, qty) => sum + qty, 0)
  const estimate = cartItems.reduce((sum, p) => {
    const prices = offers.filter((offer) => offer.productId === p.id).map((offer) => offer.price)
    return sum + (prices.length ? Math.min(...prices) * cart[p.id] : 0)
  }, 0)

  const setQuantity = (id, value) => {
    setCart((current) => ({ ...current, [id]: Math.max(0, value) }))
    setResult(null)
  }

  const optimize = async () => {
    if (!cartItems.length) return
    setOptimizing(true)
    setError('')
    try {
      const data = await api('/optimize', {
        method: 'POST',
        body: JSON.stringify({ items: cartItems.map((p) => ({ productId: p.id, quantity: cart[p.id] })), email: email || null }),
      })
      setResult(data)
    } catch (e) { setError(e.message) } finally { setOptimizing(false) }
  }

  const removeProduct = async (id) => {
    try {
      await api(`/products/${id}`, { method: 'DELETE' })
      setCart((current) => { const next = { ...current }; delete next[id]; return next })
      await refresh()
    } catch (e) { setError(`${e.message} Usuń najpierw powiązane oferty.`) }
  }

  const removeShop = async (id) => {
    try { await api(`/shops/${id}`, { method: 'DELETE' }); await refresh() }
    catch (e) { setError(`${e.message} Usuń najpierw oferty tego sklepu.`) }
  }

  const removeOffer = async (id) => {
    try { await api(`/offers/${id}`, { method: 'DELETE' }); await refresh() }
    catch (e) { setError(e.message) }
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" onClick={() => setTab('shop')}>
          <span className="brand-mark"><ShoppingBag size={19} /></span>
          <span>koszyk<span className="brand-dot">.</span></span>
        </a>
        <nav className="main-nav" aria-label="Nawigacja główna">
          <button className={tab === 'shop' ? 'nav-item active' : 'nav-item'} onClick={() => setTab('shop')}><LayoutGrid size={16} /> Zakupy</button>
          <button className={tab === 'catalog' ? 'nav-item active' : 'nav-item'} onClick={() => setTab('catalog')}><Settings2 size={16} /> Zarządzaj katalogiem</button>
        </nav>
        <div className="header-meta"><span className="online-dot" /> ceny i sklepy</div>
      </header>

      <main className="page">
        {error && <div className="alert" role="alert">{error}<button onClick={() => setError('')}>×</button></div>}
        {tab === 'shop' ? (
          <>
            <section className="hero">
              <div className="hero-copy">
                <div className="eyebrow"><Sparkles size={14} /> MĄDRZEJ, NIE DROŻEJ</div>
                <h1>Twój koszyk.<br /><span>Najlepsza cena.</span></h1>
                <p>Wybierz produkty, a my rozdzielimy zakupy między sklepy tak, żeby całość kosztowała jak najmniej.</p>
                <div className="hero-proof"><span><Check size={14} /> ceny produktów</span><span><Check size={14} /> koszty dostawy</span></div>
              </div>
              <div className="hero-art" aria-hidden="true">
                <div className="art-circle circle-back" /><div className="art-circle circle-front" />
                <div className="art-bag"><ShoppingBag size={85} strokeWidth={1.25} /></div>
                <div className="art-tag"><ArrowDownUp size={14} /> optymalna cena</div>
                <div className="art-sparkle sparkle-one">✳</div><div className="art-sparkle sparkle-two">✦</div>
              </div>
            </section>

            <div className="content-grid">
              <section className="catalog-column">
                <div className="section-heading">
                  <div><span className="eyebrow muted">KATALOG PRODUKTÓW</span><h2>Co dodajemy do koszyka?</h2></div>
                  <span className="product-count">{filtered.length} produktów</span>
                </div>
                <div className="search-box"><Search size={17} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Szukaj produktu lub kodu..." aria-label="Szukaj produktu" /><kbd>⌘ K</kbd></div>
                <div className="category-row" aria-label="Kategorie">
                  {categories.map((name) => <button key={name} onClick={() => setCategory(name)} className={category === name ? 'category-chip selected' : 'category-chip'}>{name}</button>)}
                </div>
                {loading ? <div className="empty-state"><LoaderCircle className="spin" /> Ładowanie katalogu...</div> : filtered.length ? (
                  <div className="product-list">
                    {filtered.map((product) => {
                      const prices = offers.filter((o) => o.productId === product.id).map((o) => o.price)
                      const bestPrice = prices.length ? Math.min(...prices) : null
                      return <article className="product-card" key={product.id}>
                        <div className="product-icon"><ShoppingBag size={20} /></div>
                        <div className="product-info"><span className="product-category">{product.category}</span><h3>{product.name}</h3><span className="product-code">EAN {product.barcode}</span></div>
                        <div className="product-price">{bestPrice === null ? <span className="no-price">brak ofert</span> : <><strong>{money(bestPrice)}</strong><span>od {prices.length} {prices.length === 1 ? 'sklepu' : 'sklepów'}</span></>}</div>
                        <div className="qty-control">
                          <button aria-label={`Zmniejsz ilość ${product.name}`} disabled={!cart[product.id]} onClick={() => setQuantity(product.id, (cart[product.id] || 0) - 1)}><Minus size={14} /></button>
                          <span>{cart[product.id] || 0}</span>
                          <button aria-label={`Dodaj ${product.name}`} onClick={() => setQuantity(product.id, (cart[product.id] || 0) + 1)}><Plus size={14} /></button>
                        </div>
                      </article>
                    })}
                  </div>
                ) : <div className="empty-state"><Search size={22} /> Nie znaleźliśmy produktów. Zmień wyszukiwanie lub dodaj je w katalogu.</div>}
              </section>

              <aside className="cart-panel">
                <div className="cart-title"><div><span className="eyebrow muted">TWOJE ZAMÓWIENIE</span><h2>Koszyk <span className="cart-count">{cartCount}</span></h2></div><ShoppingBag size={20} /></div>
                {cartItems.length ? <div className="cart-items">
                  {cartItems.map((item) => {
                    const lowest = Math.min(...offers.filter((o) => o.productId === item.id).map((o) => o.price).filter(Number.isFinite))
                    return <div className="cart-line" key={item.id}><div><strong>{item.name}</strong><span>{cart[item.id]} × {Number.isFinite(lowest) ? money(lowest) : 'brak oferty'}</span></div><b>{Number.isFinite(lowest) ? money(lowest * cart[item.id]) : '—'}</b><button aria-label={`Usuń ${item.name}`} onClick={() => setQuantity(item.id, 0)}><Trash2 size={15} /></button></div>
                  })}
                </div> : <div className="cart-empty"><div className="empty-bag"><ShoppingBag size={24} /></div><strong>Koszyk czeka na zakupy</strong><span>Dodaj produkty z katalogu, a znajdziemy najlepsze ceny.</span></div>}
                <div className="cart-email"><label htmlFor="email">Wyślij wynik na e-mail <span>(opcjonalnie)</span></label><input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="twoj@email.pl" /></div>
                <div className="estimate-row"><span>Szacowana wartość produktów</span><strong>{money(estimate)}</strong></div>
                <div className="shipping-note"><CircleHelp size={15} /> Dostawę doliczymy w optymalnym podziale na sklepy.</div>
                <button className="optimize-button" disabled={!cartItems.length || optimizing} onClick={optimize}>{optimizing ? <><LoaderCircle className="spin" size={17} /> Liczymy najlepszy wariant...</> : <><Sparkles size={17} /> Znajdź najtańszy koszyk</>}</button>
                {result && <div className="result-card"><div className="result-header"><div><span className="eyebrow">NAJLEPSZY WARIANT</span><h3>{money(result.total)}</h3></div><span className="result-badge"><Check size={13} /> gotowe</span></div>
                  {result.shops.map((plan) => <div className="plan-shop" key={plan.shopId}><div className="plan-shop-title"><span><Store size={15} /> {plan.shopName}</span><strong>{money(Number(plan.productsTotal) + Number(plan.deliveryCost))}</strong></div>{plan.items.map((line) => <div className="plan-item" key={line.productId}><span>{line.quantity} × {line.name}</span><span>{money(line.lineTotal)}</span></div>)}<div className="plan-delivery"><span>Dostawa</span><span>{Number(plan.deliveryCost) === 0 ? 'Darmowa' : money(plan.deliveryCost)}</span></div></div>)}
                  <div className="result-total"><span>Produkty {money(result.productsTotal)} · dostawa {money(result.deliveryTotal)}</span><strong>Łącznie {money(result.total)}</strong></div>
                  {result.emailSent && <div className="email-sent"><Check size={14} /> Wynik wysłany na e-mail</div>}
                </div>}
                <div className="cart-footnote"><ShieldIcon /> Optymalizacja uwzględnia ceny produktów i progi darmowej dostawy.</div>
              </aside>
            </div>
          </>
        ) : <CatalogAdmin products={products} shops={shops} offers={offers} refresh={refresh} setError={setError} removeProduct={removeProduct} removeShop={removeShop} removeOffer={removeOffer} />}
        <footer className="footer"><span>koszyk<span className="brand-dot">.</span> — zakupy, które mają sens</span><span><Store size={14} /> {shops.length} {shops.length === 1 ? 'sklep' : 'sklepy'} w porównaniu</span></footer>
      </main>
    </div>
  )
}

function ShieldIcon() { return <span className="shield-icon"><Check size={12} /></span> }

function CatalogAdmin({ products, shops, offers, refresh, setError, removeProduct, removeShop, removeOffer }) {
  const [section, setSection] = useState('products')
  const [editing, setEditing] = useState(null)
  const [productForm, setProductForm] = useState({ name: '', barcode: '', category: '', description: '' })
  const [shopForm, setShopForm] = useState({ name: '', deliveryCost: '', freeDeliveryThreshold: '' })
  const [offerForm, setOfferForm] = useState({ productId: '', shopId: '', price: '' })

  const startProductEdit = (item) => { setEditing(item.id); setProductForm({ name: item.name, barcode: item.barcode, category: item.category, description: item.description || '' }) }
  const startShopEdit = (item) => { setEditing(item.id); setShopForm({ name: item.name, deliveryCost: item.deliveryCost, freeDeliveryThreshold: item.freeDeliveryThreshold }) }
  const startOfferEdit = (item) => { setEditing(item.id); setOfferForm({ productId: item.productId, shopId: item.shopId, price: item.price }) }
  const reset = () => { setEditing(null); setProductForm({ name: '', barcode: '', category: '', description: '' }); setShopForm({ name: '', deliveryCost: '', freeDeliveryThreshold: '' }); setOfferForm({ productId: '', shopId: '', price: '' }) }

  const save = async (event, type) => {
    event.preventDefault()
    const data = type === 'products' ? productForm : type === 'shops'
      ? { ...shopForm, deliveryCost: Number(shopForm.deliveryCost), freeDeliveryThreshold: Number(shopForm.freeDeliveryThreshold) }
      : { ...offerForm, productId: Number(offerForm.productId), shopId: Number(offerForm.shopId), price: Number(offerForm.price) }
    const endpoint = type === 'products' ? '/products' : type === 'shops' ? '/shops' : '/offers'
    try {
      await api(editing ? `${endpoint}/${editing}` : endpoint, { method: editing ? 'PUT' : 'POST', body: JSON.stringify(data) })
      reset()
      await refresh()
    } catch (e) { setError(e.message) }
  }

  return <section className="admin-page">
    <div className="section-heading admin-heading"><div><span className="eyebrow muted">USTAWIENIA SYSTEMU</span><h2>Zarządzaj katalogiem</h2><p>Aktualizuj produkty, sklepy i ceny, aby porównanie było zawsze dokładne.</p></div><div className="admin-stat"><strong>{products.length + shops.length + offers.length}</strong><span>elementów katalogu</span></div></div>
    <div className="admin-tabs">{[['products', 'Produkty', products.length], ['shops', 'Sklepy', shops.length], ['offers', 'Oferty cenowe', offers.length]].map(([key, title, count]) => <button className={section === key ? 'admin-tab active' : 'admin-tab'} key={key} onClick={() => { setSection(key); reset() }}>{title}<span>{count}</span></button>)}</div>
    <div className="admin-layout">
      <form className="admin-form" onSubmit={(e) => save(e, section)}>
        <span className="eyebrow muted">{editing ? 'EDYCJA' : 'NOWY WPIS'}</span><h3>{editing ? 'Edytuj' : 'Dodaj'} {section === 'products' ? 'produkt' : section === 'shops' ? 'sklep' : 'ofertę'}</h3>
        {section === 'products' && <><label>Nazwa produktu<input required value={productForm.name} onChange={(e) => setProductForm({ ...productForm, name: e.target.value })} placeholder="np. Kawa mielona" /></label><label>Kod kreskowy<input required value={productForm.barcode} onChange={(e) => setProductForm({ ...productForm, barcode: e.target.value })} placeholder="5901234567890" /></label><label>Kategoria<input required value={productForm.category} onChange={(e) => setProductForm({ ...productForm, category: e.target.value })} placeholder="np. Napoje" /></label><label>Opis <span>(opcjonalnie)</span><textarea value={productForm.description} onChange={(e) => setProductForm({ ...productForm, description: e.target.value })} rows="3" /></label></>}
        {section === 'shops' && <><label>Nazwa sklepu<input required value={shopForm.name} onChange={(e) => setShopForm({ ...shopForm, name: e.target.value })} placeholder="np. Sklep lokalny" /></label><label>Koszt dostawy (zł)<input required type="number" min="0" step="0.01" value={shopForm.deliveryCost} onChange={(e) => setShopForm({ ...shopForm, deliveryCost: e.target.value })} /></label><label>Próg darmowej dostawy (zł)<input required type="number" min="0" step="0.01" value={shopForm.freeDeliveryThreshold} onChange={(e) => setShopForm({ ...shopForm, freeDeliveryThreshold: e.target.value })} /></label><p className="form-hint"><CircleHelp size={14} /> Darmowa dostawa nalicza się, gdy wartość produktów w sklepie osiągnie próg.</p></>}
        {section === 'offers' && <><label>Produkt<select required value={offerForm.productId} onChange={(e) => setOfferForm({ ...offerForm, productId: e.target.value })}><option value="">Wybierz produkt</option>{products.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}</select></label><label>Sklep<select required value={offerForm.shopId} onChange={(e) => setOfferForm({ ...offerForm, shopId: e.target.value })}><option value="">Wybierz sklep</option>{shops.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select></label><label>Cena produktu (zł)<input required type="number" min="0" step="0.01" value={offerForm.price} onChange={(e) => setOfferForm({ ...offerForm, price: e.target.value })} /></label></>}
        <div className="form-actions"><button className="optimize-button" type="submit"><Check size={16} /> {editing ? 'Zapisz zmiany' : 'Dodaj do katalogu'}</button>{editing && <button className="cancel-button" type="button" onClick={reset}>Anuluj</button>}</div>
      </form>
      <div className="admin-list">
        <div className="admin-list-head"><h3>{section === 'products' ? 'Produkty' : section === 'shops' ? 'Sklepy' : 'Ceny i oferty'}</h3><span>{section === 'products' ? products.length : section === 'shops' ? shops.length : offers.length} pozycji</span></div>
        {section === 'products' && products.map((p) => <div className="admin-row" key={p.id}><div className="admin-row-icon"><ShoppingBag size={16} /></div><div className="admin-row-main"><strong>{p.name}</strong><span>{p.category} · EAN {p.barcode}</span></div><button className="text-action" onClick={() => startProductEdit(p)}>Edytuj</button><button className="icon-action" aria-label={`Usuń ${p.name}`} onClick={() => removeProduct(p.id)}><Trash2 size={15} /></button></div>)}
        {section === 'shops' && shops.map((s) => <div className="admin-row" key={s.id}><div className="admin-row-icon shop"><Store size={16} /></div><div className="admin-row-main"><strong>{s.name}</strong><span>Dostawa {money(s.deliveryCost)} · darmowa od {money(s.freeDeliveryThreshold)}</span></div><button className="text-action" onClick={() => startShopEdit(s)}>Edytuj</button><button className="icon-action" aria-label={`Usuń ${s.name}`} onClick={() => removeShop(s.id)}><Trash2 size={15} /></button></div>)}
        {section === 'offers' && offers.map((o) => <div className="admin-row" key={o.id}><div className="admin-row-icon price"><ArrowDownUp size={16} /></div><div className="admin-row-main"><strong>{products.find((p) => p.id === o.productId)?.name || 'Produkt'} <span className="offer-at">w</span> {shops.find((s) => s.id === o.shopId)?.name || 'Sklep'}</strong><span>Cena jednostkowa</span></div><b className="admin-price">{money(o.price)}</b><button className="text-action" onClick={() => startOfferEdit(o)}>Edytuj</button><button className="icon-action" aria-label="Usuń ofertę" onClick={() => removeOffer(o.id)}><Trash2 size={15} /></button></div>)}
        {((section === 'products' && !products.length) || (section === 'shops' && !shops.length) || (section === 'offers' && !offers.length)) && <div className="empty-state">Brak wpisów — dodaj pierwszy po lewej stronie.</div>}
      </div>
    </div>
  </section>
}