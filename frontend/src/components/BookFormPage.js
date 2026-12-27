import React, { useState, useCallback, useEffect, useRef } from 'react';
import { useParams, useNavigate, useSearchParams, useLocation } from 'react-router-dom';
import axios from 'axios';
import { createPortal } from 'react-dom';
import './Books.css';
import { API_BASE_URL } from './Config';
import { LIBRARY_PATH } from '../config';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../AuthContext';
import SearchableSelect from './SearchableSelect';

// ============================================================
// Apple Design System - Book Creation/Update Page (JavaScript)
// ============================================================

// --- Predefined Option Lists ---

const BINDING_TYPES = ['精装', '平装', '盒装', '线装'];
const PAPER_TYPES = ['铜版纸', '胶版纸', '宣纸', '轻型纸', '纯质纸', '书写纸', '雅致纸', '特种纸'];
const LANGUAGES = ['中文', '繁体中文', '英文', '中文/英文', '日文'];
const COMPOSE_TYPES = ['横排', '竖排'];
const DEFAULT_BOOK_OPTIONS = {
  binding_types: BINDING_TYPES,
  paper_types: PAPER_TYPES,
  languages: LANGUAGES,
  compose_types: COMPOSE_TYPES,
};
const PURCHASE_STORES = [
  '京东自营', '京东文轩', '京东博库', '壹书堂', '广西师范大学出版社',
  '摩点众筹', '当当自营', '孔夫子旧书网', '淘宝', '拼多多',
  '抖音', '微店', '小红书', '西西弗书店', '中图网',
  '快团团', '齐鲁书社', '浙江古籍出版社', '纸上声音',
];

const DEFAULT_NATIONS = ["无"];

// --- Design Tokens ---

const TYPOGRAPHY = {
  fontDisplay: '-apple-system, BlinkMacSystemFont, "SF Pro Display", "SF Pro Icons", "Helvetica Neue", Helvetica, Arial, sans-serif',
  fontText: '-apple-system, BlinkMacSystemFont, "SF Pro Text", "SF Pro Icons", "Helvetica Neue", Helvetica, Arial, sans-serif',
  hero: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Display", sans-serif',
    fontSize: '56px',
    fontWeight: 600,
    lineHeight: 1.07,
    letterSpacing: '-0.28px',
  },
  sectionHeading: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Display", sans-serif',
    fontSize: '40px',
    fontWeight: 600,
    lineHeight: 1.10,
    letterSpacing: 'normal',
  },
  tileHeading: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Display", sans-serif',
    fontSize: '28px',
    fontWeight: 400,
    lineHeight: 1.14,
    letterSpacing: '0.196px',
  },
  cardTitle: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Display", sans-serif',
    fontSize: '21px',
    fontWeight: 700,
    lineHeight: 1.19,
    letterSpacing: '0.231px',
  },
  subHeading: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Display", sans-serif',
    fontSize: '21px',
    fontWeight: 400,
    lineHeight: 1.19,
    letterSpacing: '0.231px',
  },
  body: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '17px',
    fontWeight: 400,
    lineHeight: 1.47,
    letterSpacing: '-0.374px',
  },
  bodyEmphasis: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '17px',
    fontWeight: 600,
    lineHeight: 1.24,
    letterSpacing: '-0.374px',
  },
  button: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '17px',
    fontWeight: 400,
    lineHeight: 2.41,
    letterSpacing: 'normal',
  },
  link: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '14px',
    fontWeight: 400,
    lineHeight: 1.43,
    letterSpacing: '-0.224px',
  },
  caption: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '14px',
    fontWeight: 400,
    lineHeight: 1.29,
    letterSpacing: '-0.224px',
  },
  micro: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", sans-serif',
    fontSize: '12px',
    fontWeight: 400,
    lineHeight: 1.33,
    letterSpacing: '-0.12px',
  },
};

// --- Components ---


function Section({ children, dark = false, style = {} }) {
  const sectionStyle = {
    width: '100%',
    minHeight: '60vh',
    display: 'flex',
    flexDirection: 'column',
    alignItems: 'center',
    justifyContent: 'center',
    padding: '56px 24px',
    position: 'relative',
    ...style,
  };

  return (
    <section
      className={`book-form-section${dark ? ' book-form-section--dark' : ''}`}
      style={sectionStyle}
    >
      {children}
    </section>
  );
}

function Container({ children, maxWidth = '980px', style = {} }) {
  return (
    <div style={{
      width: '100%',
      maxWidth,
      margin: '0 auto',
      ...style,
    }}>
      {children}
    </div>
  );
}

function AppleButton({
  variant = 'primary',
  children,
  onClick,
  type = 'button',
  disabled = false,
  style = {},
}) {
  const variantClass = {
    primary: 'book-form-btn--primary',
    secondary: 'book-form-btn--secondary',
    pill: 'book-form-btn--pill',
    'pill-outline': 'book-form-btn--ghost',
  }[variant] || 'book-form-btn--primary';

  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`book-form-btn ${variantClass}`}
      style={style}
    >
      {children}
    </button>
  );
}

function AppleInput({
  label,
  value,
  onChange,
  type = 'text',
  placeholder,
  required = false,
  dark = false,
  multiline = false,
  rows = 4,
  style = {},
  error,
}) {
  const inputClass = `book-form-input${multiline ? ' book-form-textarea' : ''}${dark ? ' book-form-input--dark' : ''}`;

  const inputElement = multiline ? (
    <textarea
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      required={required}
      rows={rows}
      className={inputClass}
      style={{ minHeight: `${rows * 24}px` }}
    />
  ) : (
    <input
      type={type}
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      required={required}
      className={inputClass}
    />
  );

  return (
    <div className="book-form-field" style={style}>
      <label className={`book-form-label${dark ? ' book-form-label--dark' : ''}`}>
        {label}
        {required && <span className="book-form-required">*</span>}
      </label>
      {inputElement}
      {error && (
        <div className="book-form-error">
          {error}
        </div>
      )}
    </div>
  );
}

function AppleSelect({
  label,
  value,
  onChange,
  options,
  placeholder = 'Select...',
  required = false,
  dark = false,
  style = {},
}) {
  return (
    <div className="book-form-field">
      <label className={`book-form-label${dark ? ' book-form-label--dark' : ''}`}>
        {label}
        {required && <span className="book-form-required">*</span>}
      </label>
      <select
        value={value ?? ''}
        onChange={(e) => {
          const val = e.target.value;
          onChange(val === '' ? null : Number(val));
        }}
        required={required}
        className={`book-form-input book-form-select${dark ? ' book-form-input--dark' : ''}`}
        style={style}
      >
        <option value="" disabled>{placeholder}</option>
        {options.map((opt) => (
          <option key={opt.id} value={opt.id}>{opt.name}</option>
        ))}
      </select>
    </div>
  );
}

// --- Combobox Component (dropdown + free text) ---

function AppleCombobox({
  label,
  value,
  onChange,
  options,
  placeholder = 'Select or type...',
  required = false,
  dark = false,
  style = {},
  error,
}) {
  const datalistId = `datalist-${label.replace(/\s+/g, '-')}`;

  return (
    <div className="book-form-field">
      <label className={`book-form-label${dark ? ' book-form-label--dark' : ''}`}>
        {label}
        {required && <span className="book-form-required">*</span>}
      </label>
      <input
        type="text"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        required={required}
        list={datalistId}
        className={`book-form-input${dark ? ' book-form-input--dark' : ''}`}
        style={style}
      />
      <datalist id={datalistId}>
        {options.map((opt, idx) => (
          <option key={idx} value={opt} />
        ))}
      </datalist>
      {error && (
        <div className="book-form-error">
          {error}
        </div>
      )}
    </div>
  );
}


// --- Main Component ---


function BookFormPage() {
  const { t } = useTranslation();
  const { bookId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const mode = bookId ? 'edit' : 'create';
  const [searchParams] = useSearchParams();
  const isWishlist = searchParams.get('wishlist') === 'true';
  const { isAuthenticated } = useAuth();

  const [formData, setFormData] = useState({
    isbn: '',
    title_cn: '',
    title: '',
    author_ids: [],
    translator: '',
    publisher_id: null,
    publish_date: '',
    brand_id: null,
    book_series_id: null,
    binding_type: '精装',
    paper_type: '胶版纸',
    pages: 1,
    book_count: 1,
    language: '中文',
    compose_type: '横排',
    purchase_price: null,
    purchase_date: new Date().toISOString().split('T')[0],
    thumb_image: '',
    link: '',
    category_id: null,
    bookshelf_id: null,
    read_state: 'unread',
    catalog: '',
    introduction: '',
    summary: '',
    registered: false,
    edition: '',
    printing_info: '',
    printed_number: null,
    douban_score: null,
    purchase_store: '',
    tags: [],
    in_wish: false,
  });

  useEffect(() => {
    const isbnParam = searchParams.get('isbn');
    if (isbnParam && !bookId) {
      setFormData((prev) => (prev.isbn ? prev : { ...prev, isbn: isbnParam }));
    }
  }, [searchParams, bookId]);

  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitSuccess, setSubmitSuccess] = useState(false);
  const [isbnLookupLoading, setIsbnLookupLoading] = useState(false);

  const [apiThumbUrl, setApiThumbUrl] = useState('');
  // --- API Data ---
  const [authors, setAuthors] = useState([]);
  const [publishers, setPublishers] = useState([]);
  const [brands, setBrands] = useState([]);
  const [series, setSeries] = useState([]);
  const [categories, setCategories] = useState([]);
  const [showSeriesModal, setShowSeriesModal] = useState(false);
  const [seriesFormData, setSeriesFormData] = useState({ name: '', intro: '' });
  const [seriesSaving, setSeriesSaving] = useState(false);
  const [showPublisherModal, setShowPublisherModal] = useState(false);
  const [publisherFormData, setPublisherFormData] = useState({ name: '', intro: '', logo: '' });
  const [publisherSaving, setPublisherSaving] = useState(false);
  const [showBrandModal, setShowBrandModal] = useState(false);
  const [brandFormData, setBrandFormData] = useState({ name: '', intro: '' });
  const [brandSaving, setBrandSaving] = useState(false);
  const [bookshelves, setBookshelves] = useState([]);
  const [showBookshelfModal, setShowBookshelfModal] = useState(false);
  const [bookshelfFormData, setBookshelfFormData] = useState({ name: '', intro: '' });
  const [bookshelfSaving, setBookshelfSaving] = useState(false);
  const [showCategoryModal, setShowCategoryModal] = useState(false);
  const [categoryFormData, setCategoryFormData] = useState({ name: '', intro: '', parent: '' });
  const [categorySaving, setCategorySaving] = useState(false);
  const [showAuthorModal, setShowAuthorModal] = useState(false);
  const [authorFormData, setAuthorFormData] = useState({ name: '', name_cn: '', nation: '无', dynasty: '', intro: '', photo: '' });
  const [authorSaving, setAuthorSaving] = useState(false);
  const [nations, setNations] = useState(DEFAULT_NATIONS);
  const [dynasties, setDynasties] = useState([]);

  useEffect(() => {
    Promise.all([
      axios.get(`${window.location.origin}${API_BASE_URL}/authors/nations`),
      axios.get(`${window.location.origin}${API_BASE_URL}/authors/dynasties`),
    ]).then(([nr, dr]) => {
      setNations(nr.data.nations || DEFAULT_NATIONS);
      setDynasties(dr.data.dynasties || []);
    }).catch(() => {});
  }, []);

  useEffect(() => {
    const fetchAll = async () => {
      const apis = [
        { key: 'authors', url: `${window.location.origin}${API_BASE_URL}/authors/?limit=10000` },
        { key: 'publishers', url: `${window.location.origin}${API_BASE_URL}/publishers/?limit=1000` },
        { key: 'brands', url: `${window.location.origin}${API_BASE_URL}/brands/?limit=1000` },
        { key: 'series', url: `${window.location.origin}${API_BASE_URL}/series/?limit=1000` },
        { key: 'categories', url: `${window.location.origin}${API_BASE_URL}/categories/?limit=1000` },
        { key: 'bookshelves', url: `${window.location.origin}${API_BASE_URL}/bookshelves/?limit=1000` },
      ];
      const results = await Promise.allSettled(
        apis.map(api => axios.get(api.url))
      );
      results.forEach((r, i) => {
        if (r.status === 'fulfilled') {
          const data = r.value.data;
          const key = apis[i].key;
          const list = data[key] || data[key + 'Data'] || [];
          const normalized = list.map(item => ({
            id: item.id,
            name: item.name_cn || item.name || item.path || item.title,
            ...(key === 'authors' ? { name_cn: item.name_cn, name_en: item.name, nation: item.nation, dynasty: item.dynasty } : {}),
            ...(key === 'categories' ? { _path: item.path, _rawName: item.name } : {}),
          }));
          switch (key) {
            case 'authors': setAuthors(normalized); break;
            case 'publishers': setPublishers(normalized); break;
            case 'brands': setBrands(normalized); break;
            case 'series': setSeries(normalized); break;
            case 'categories': {
              const withPath = normalized.map(c => {
                const { _path, _rawName, ...rest } = c;
                return { ...rest, name: c._path || c._rawName };
              });
              setCategories(withPath);
              break;
            }
            case 'bookshelves': setBookshelves(normalized); break;
            default: break;
          }
        }
      });
    };
    fetchAll();
  }, []);

  const [purchaseStores, setPurchaseStores] = useState(PURCHASE_STORES);
  useEffect(() => {
    axios.get(`${window.location.origin}${API_BASE_URL}/config/purchase-stores`)
      .then(res => setPurchaseStores(res.data.purchase_stores || PURCHASE_STORES))
      .catch(() => {});
  }, []);

  const [bookOptions, setBookOptions] = useState(DEFAULT_BOOK_OPTIONS);
  useEffect(() => {
    axios.get(`${window.location.origin}${API_BASE_URL}/config/book-options`)
      .then(res => {
        const data = res.data || {};
        setBookOptions(prev => ({
          binding_types: data.binding_types?.length ? data.binding_types : prev.binding_types,
          paper_types: data.paper_types?.length ? data.paper_types : prev.paper_types,
          languages: data.languages?.length ? data.languages : prev.languages,
          compose_types: data.compose_types?.length ? data.compose_types : prev.compose_types,
        }));
      })
      .catch(() => {});
  }, []);

  const updateField = useCallback((field, value) => {
    setFormData(prev => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors(prev => {
        const next = { ...prev };
        delete next[field];
        return next;
      });
    }
  }, [errors]);

  const handleLookupIsbn = useCallback(async () => {
    const isbn = (formData.isbn || '').replace(/[^0-9Xx]/g, '');
    if (isbn.length < 10) {
      alert('Please enter a valid ISBN first');
      return;
    }
    setIsbnLookupLoading(true);
    try {
      const res = await axios.get(`${window.location.origin}${API_BASE_URL}/isbn/${isbn}`);
      const data = res.data;

      setFormData(prev => {
        const next = { ...prev };
        const fill = (key, value) => {
          if (value != null && value !== '' && !next[key]) {
            next[key] = value;
          }
        };

        fill('isbn', data.isbn);
        fill('title', data.title);
        fill('title_cn', data.title_cn);
        fill('publish_date', data.publish_date);
        fill('pages', data.pages);
        fill('price', data.price);
        fill('introduction', data.introduction);
        fill('thumb_image', data.thumb_image);
        fill('binding_type', data.binding_type);
        fill('douban_score', data.douban_score);
        fill('translator', data.translator);
        if (data.thumb_image) setApiThumbUrl(data.thumb_image);
        fill('link', data.link);
        fill('catalog', data.catalog);
        fill('language', data.language);
        fill('paper_type', data.paper_type);
        fill('compose_type', data.compose_type);
        fill('edition', data.edition);
        fill('printing_info', data.printing_info);
        fill('printed_number', data.printed_number);
        fill('book_count', data.book_count);

        // Brand: use ID from API
        if (data.brand_id && !next.brand_id) {
          next.brand_id = data.brand_id;
        }

        // Category: use ID from API
        if (data.category_id && !next.category_id) {
          next.category_id = data.category_id;
        }

        // Book Series: use ID from API
        if (data.book_series_id && !next.book_series_id) {
          next.book_series_id = data.book_series_id;
        }

        // Authors: use IDs from API
        if (data.author_ids?.length && !next.author_ids?.length) {
          next.author_ids = data.author_ids;
        }

        // Publisher: use ID from API
        if (data.publisher_id && !next.publisher_id) {
          next.publisher_id = data.publisher_id;
        }

        return next;
      });

      // Populate author name map for pill display
      if (data.author_ids?.length) {
        setAuthorNameMap(prev => {
          const nameMap = { ...prev };
          data.author_ids.forEach((id, i) => {
            if (data.author_names?.[i]) nameMap[id] = data.author_names[i];
          });
          return nameMap;
        });
      }
    } catch (err) {
      const msg = err.response?.data?.detail || 'Failed to look up ISBN';
      alert(msg);
    } finally {
      setIsbnLookupLoading(false);
    }
  }, [formData.isbn, publishers, authors]);

  const [loadingBook, setLoadingBook] = useState(mode === 'edit');
  
  useEffect(() => {
    if (mode === 'edit' && bookId) {
      const fetchBook = async () => {
        setLoadingBook(true);
        try {
          const response = await axios.get(`${window.location.origin}/api/books/${bookId}`);
          const data = response.data;
          setFormData({
            isbn: data.isbn || '',
            title_cn: data.title_cn || '',
            title: data.title || '',
            author_ids: data.authors?.map(a => a.id) || [],
            ...(() => {
              // Capture author names from edit API response as fallback
              const map = {};
              (data.authors || []).forEach(a => { map[a.id] = a.name; });
              setAuthorNameMap(map);
              return {};
            })(),
            translator: data.translator || '',
            publisher_id: data.publisher?.id || null,
            publish_date: data.publish_date ? data.publish_date.substring(0, 10) : '',
            brand_id: data.brand?.id || null,
            book_series_id: data.book_series?.id || null,
            binding_type: data.binding_type || '',
            paper_type: data.paper_type || '',
            pages: data.pages || null,
            book_count: data.book_count || null,
            language: data.language || '',
            compose_type: data.compose_type || '',
            price: data.price || null,
            purchase_price: data.purchase_price || null,
            purchase_date: data.purchase_date ? data.purchase_date.substring(0, 10) : '',
            thumb_image: data.thumb_image || '',
            link: data.link || '',
            category_id: data.category?.id || null,
            bookshelf_id: data.bookshelf?.id || null,
            read_state: data.read_state || '',
            catalog: data.catalog || '',
            introduction: data.introduction || '',
            summary: data.summary || '',
            registered: data.registered || false,
            edition: data.edition || '',
            printing_info: data.printing_info || '',
            printed_number: data.printed_number || null,
            douban_score: data.douban_score || null,
            purchase_store: data.purchase_store || '',
            tags: data.tags || [],
            in_wish: data.in_wish || false,
          });
        } catch (error) {
          console.error('Error fetching book for edit:', error);
        }
        setLoadingBook(false);
      };
      fetchBook();
    }
  }, [bookId, mode]);

  const validateForm = () => {
    const newErrors = {};
    
    if (!formData.title_cn.trim() && !formData.title.trim()) {
      newErrors.title = 'Title (CN or EN) is required';
    }
    if (!formData.isbn.trim()) {
      newErrors.isbn = 'ISBN is required';
    }
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!validateForm()) return;

    setIsSubmitting(true);

    // Build payload — strip null for creation (Pydantic rejects null for required fields)
    let payload = formData;
    if (mode === 'create') {
      const clean = {};
      for (const [key, value] of Object.entries(formData)) {
        if (value !== null && value !== undefined) {
          clean[key] = value;
        }
      }
      payload = clean;
    }
    if (isWishlist) {
      payload = { ...payload, in_wish: true };
    }

    try {
      if (mode === 'edit' && bookId) {
        await axios.put(`${window.location.origin}/api/books/${bookId}`, payload);
      } else {
        await axios.post(`${window.location.origin}/api/books/`, payload);
      }
      setIsSubmitting(false);
      setSubmitSuccess(true);

      setTimeout(() => {
        setSubmitSuccess(false);
        // Return to the page that opened the form, otherwise the book list
        navigate(location.state?.from || `${LIBRARY_PATH}/books`);
      }, 1500);
    } catch (error) {
      console.error('Error saving book:', error);
      setIsSubmitting(false);
    }
  };
  const handleAddNewPublisher = useCallback(() => {
    setPublisherFormData({ name: '', intro: '', logo: '' });
    setShowPublisherModal(true);
  }, []);
  const handleSavePublisher = useCallback(async () => {
    if (!publisherFormData.name.trim()) return;
    setPublisherSaving(true);
    try {
      const res = await axios.post(`${window.location.origin}/api/publishers/`, publisherFormData);
      const newItem = { id: res.data.id, name: res.data.name };
      setPublishers(prev => [...prev, newItem]);
      updateField('publisher_id', newItem.id);
      setShowPublisherModal(false);
      setPublisherFormData({ name: '', intro: '', logo: '' });
    } catch (err) {
      console.error('Error creating publisher:', err);
    } finally {
      setPublisherSaving(false);
    }
  }, [publisherFormData, updateField]);
  const handleAddNewBrand = useCallback(() => {
    setBrandFormData({ name: '', intro: '' });
    setShowBrandModal(true);
  }, []);
  const handleSaveBrand = useCallback(async () => {
    if (!brandFormData.name.trim()) return;
    setBrandSaving(true);
    try {
      const res = await axios.post(`${window.location.origin}/api/brands/`, brandFormData);
      const newItem = { id: res.data.id, name: res.data.name };
      setBrands(prev => [...prev, newItem]);
      updateField('brand_id', newItem.id);
      setShowBrandModal(false);
      setBrandFormData({ name: '', intro: '' });
    } catch (err) {
      console.error('Error creating brand:', err);
    } finally {
      setBrandSaving(false);
    }
  }, [brandFormData, updateField]);

  const handleAddNewBookshelf = useCallback(() => {
    setBookshelfFormData({ name: '', intro: '' });
    setShowBookshelfModal(true);
  }, []);

  const handleSaveBookshelf = useCallback(async () => {
    if (!bookshelfFormData.name.trim()) return;
    setBookshelfSaving(true);
    try {
      const res = await axios.post(`${window.location.origin}${API_BASE_URL}/bookshelves/`, bookshelfFormData);
      const newItem = { id: res.data.id, name: res.data.name };
      setBookshelves(prev => [...prev, newItem]);
      updateField('bookshelf_id', newItem.id);
      setShowBookshelfModal(false);
    } catch (err) {
      alert('Failed to create bookshelf');
      setBookshelfSaving(false);
    }
  }, [bookshelfFormData, updateField]);

  const handleAddNewAuthor = useCallback(() => {
    setAuthorFormData({ name: '', name_cn: '', nation: '无', dynasty: '', intro: '', photo: '' });
    setShowAuthorModal(true);
  }, []);

  const handleSaveAuthor = useCallback(async () => {
    if (!authorFormData.name.trim()) return;
    setAuthorSaving(true);
    try {
      const res = await axios.post(`${window.location.origin}/api/authors/`, authorFormData);
      const newItem = { id: res.data.id, name: res.data.name, name_cn: res.data.name_cn };
      setAuthors(prev => [...prev, newItem]);
      updateField('author_ids', [...(formData.author_ids || []), newItem.id]);
      setShowAuthorModal(false);
      setAuthorFormData({ name: '', name_cn: '', nation: '无', dynasty: '', intro: '', photo: '' });
    } catch (err) {
      console.error('Error creating author:', err);
    } finally {
      setAuthorSaving(false);
    }
  }, [authorFormData, updateField, formData.author_ids]);

  const handleAddNewCategory = useCallback(() => {
    setCategoryFormData({ name: '', intro: '' });
    setShowCategoryModal(true);
  }, []);

  const handleSaveCategory = useCallback(async () => {
    if (!categoryFormData.name.trim()) return;
    setCategorySaving(true);
    try {
      const payload = { name: categoryFormData.name, intro: categoryFormData.intro };
      if (categoryFormData.parent) payload.parent = parseInt(categoryFormData.parent);
      const res = await axios.post(`${window.location.origin}/api/categories/`, payload);
      const newItem = { id: res.data.id, name: res.data.path || res.data.name };
      setCategories(prev => [...prev, newItem]);
      updateField('category_id', newItem.id);
      setShowCategoryModal(false);
      setCategoryFormData({ name: '', intro: '', parent: '' });
    } catch (err) {
      console.error('Error creating category:', err);
    } finally {
      setCategorySaving(false);
    }
  }, [categoryFormData, updateField]);

  const handleAddNewSeries = useCallback(() => {
    setSeriesFormData({ name: '', intro: '' });
    setShowSeriesModal(true);
  }, []);

  const handleSaveSeries = useCallback(async () => {
    if (!seriesFormData.name.trim()) return;
    setSeriesSaving(true);
    try {
      const res = await axios.post(`${window.location.origin}/api/series/`, seriesFormData);
      const newItem = { id: res.data.id, name: res.data.name };
      setSeries(prev => [...prev, newItem]);
      updateField('book_series_id', newItem.id);
      setShowSeriesModal(false);
      setSeriesFormData({ name: '', intro: '' });
    } catch (err) {
      console.error('Error creating series:', err);
    } finally {
      setSeriesSaving(false);
    }
  }, [seriesFormData, updateField]);

  const [authorSearch, setAuthorSearch] = useState('');
  const [authorDropdownOpen, setAuthorDropdownOpen] = useState(false);
  const [authorNameMap, setAuthorNameMap] = useState({});  // id → formatted name fallback
  const authorWrapperRef = useRef(null);
  const authorDropdownRef = useRef(null);

  // Close author dropdown on scroll outside the dropdown
  useEffect(() => {
    if (!authorDropdownOpen) return;
    const close = (e) => {
      if (authorDropdownRef.current && authorDropdownRef.current.contains(e.target)) return;
      setAuthorDropdownOpen(false);
    };
    window.addEventListener('scroll', close, true);
    return () => window.removeEventListener('scroll', close, true);
  }, [authorDropdownOpen]);
  const handleAuthorToggle = (authorId) => {

    setFormData(prev => {
      const current = prev.author_ids;
      const updated = current.includes(authorId)
        ? current.filter(id => id !== authorId)
        : [...current, authorId];
      return { ...prev, author_ids: updated };
    });
  };

  const handleAuthorAdd = (authorId) => {
    setFormData(prev => {
      if (prev.author_ids.includes(authorId)) return prev;
      return { ...prev, author_ids: [...prev.author_ids, authorId] };
    });
    setAuthorSearch('');
    setAuthorDropdownOpen(false);
  };

  const handleAuthorRemove = (authorId) => {
    setFormData(prev => ({
      ...prev,
      author_ids: prev.author_ids.filter(id => id !== authorId),
    }));
  };

  const formatAuthorName = (a) => {
    const prefix = a.dynasty ? `[${a.dynasty}]` : (a.nation ? `[${a.nation}]` : '');
    const displayName = a.name_cn || a.name_en || a.name;
    return prefix ? `${prefix} ${displayName}` : displayName;
  };

  const filteredAuthors = authors.filter(a =>
    !formData.author_ids.includes(a.id) &&
    (a.name.toLowerCase().includes(authorSearch.toLowerCase()) ||
     (a.name_en && a.name_en.toLowerCase().includes(authorSearch.toLowerCase())))
  );

  const authorDropdownPos = (() => {
    if (!authorDropdownOpen || !authorWrapperRef.current) return null;
    const rect = authorWrapperRef.current.getBoundingClientRect();
    return {
      top: rect.bottom + window.scrollY,
      left: rect.left + window.scrollX,
      width: rect.width,
    };
  })();

  const handleTagAdd = (tag) => {
    if (tag.trim() && !formData.tags.includes(tag.trim())) {
      setFormData(prev => ({ ...prev, tags: [...prev.tags, tag.trim()] }));
    }
  };

  const handleTagRemove = (tag) => {
    setFormData(prev => ({ ...prev, tags: prev.tags.filter(t => t !== tag) }));
  };

  // --- Sections ---

  const heroSection = (
    <Section dark style={{ minHeight: '40vh', paddingTop: '120px' }}>
      <Container>
        <h1 className="book-form-hero-title">
          {mode === 'create' ? 'Add New Book' : 'Update Book'}
        </h1>
        <p className="book-form-hero-subtitle">
          {mode === 'create' 
            ? 'Register a new book to your personal library collection.' 
            : 'Update the details of your existing book record.'}
        </p>
        <div style={{ display: 'flex', gap: '16px', justifyContent: 'center' }}>
          <AppleButton variant="pill" onClick={() => window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' })}>
            Scroll to Form ↓
          </AppleButton>
        </div>
      </Container>
    </Section>
  );

  const basicInfoSection = (
    <Section dark style={{ padding: '80px 24px' }}>
      <Container>
        <h2 className="book-form-section-title">
          Basic Information
        </h2>
        
        <div style={{ 
          display: 'grid', 
          gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', 
          gap: '0 32px',
          maxWidth: '800px',
          margin: '0 auto',
        }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <div style={{ flex: 1 }}>
                <AppleInput
                  label={t('bookForm.isbn')}
                  value={formData.isbn}
                  onChange={(v) => updateField('isbn', v)}
                  placeholder="978-7-..."
                  required
                  error={errors.isbn}
                  dark
                />
              </div>
              <button
                type="button"
                onClick={handleLookupIsbn}
                disabled={isbnLookupLoading}
                className="book-form-btn book-form-btn--primary"
                style={{
                  whiteSpace: 'nowrap',
                  alignSelf: 'center',
                  flexShrink: 0,
                  marginBottom: 0,
                  padding: '12px 18px',
                }}
              >
                {isbnLookupLoading ? '...' : 'Lookup'}
              </button>
            </div>
          </div>
          
          <AppleInput
            label={t('bookForm.titleCn')}
            value={formData.title_cn}
            onChange={(v) => updateField('title_cn', v)}
            placeholder="书名"
            required
            error={errors.title_cn}
            dark
          />
          
          <AppleInput
            label="Title (Original)"
            value={formData.title}
            onChange={(v) => updateField('title', v)}
            placeholder="Original Title"
            dark
          />
          
          <AppleInput
            label={t('bookForm.translator')}
            value={formData.translator}
            onChange={(v) => updateField('translator', v)}
            placeholder="Translator name"
            dark
          />

          <div ref={authorWrapperRef} style={{ marginBottom: '24px', width: '100%' }}>
            <label className="book-form-label book-form-label--dark book-form-label-row">
              <span>Authors {errors.author_ids && <span className="book-form-error-inline">({errors.author_ids})</span>}</span>
              {isAuthenticated && (
                <button type="button" onClick={handleAddNewAuthor} className="book-form-add-link">
                  + New Author
                </button>
              )}
            </label>

            {/* Selected author pills */}
            {formData.author_ids.length > 0 && (
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginBottom: '8px' }}>
                {formData.author_ids.map(id => {
                  const author = authors.find(a => a.id === id);
                  return (
                    <span key={id} className="book-form-chip">
                      {author ? formatAuthorName(author) : (authorNameMap[id] || `ID:${id}`)}
                      <button type="button" onClick={() => handleAuthorRemove(id)} className="book-form-chip-remove">×</button>
                    </span>
                  );
                })}
              </div>
            )}

            {/* Search input */}
            <input
              type="text"
              value={authorSearch}
              onChange={(e) => {
                setAuthorSearch(e.target.value);
                setAuthorDropdownOpen(true);
              }}
              onFocus={() => setAuthorDropdownOpen(true)}
              onBlur={(e) => setTimeout(() => setAuthorDropdownOpen(false), 150)}
              placeholder="Search authors..."
              className="book-form-input book-form-input--dark"
            />


            {/* Dropdown via portal */}
            {authorDropdownOpen && filteredAuthors.length > 0 && authorDropdownPos && createPortal(
              <div
                ref={authorDropdownRef}
                className="searchable-select__dropdown searchable-select__dropdown--dark"
                style={{
                  position: 'absolute',
                  top: authorDropdownPos.top,
                  left: authorDropdownPos.left,
                  width: authorDropdownPos.width,
                }}
                onMouseDown={(e) => e.preventDefault()}
              >
                {filteredAuthors.map(a => (
                  <div
                    key={a.id}
                    onClick={() => handleAuthorAdd(a.id)}
                    className="searchable-select__option searchable-select__option--dark"
                  >
                    {formatAuthorName(a)}
                  </div>
                ))}
              </div>,
              document.body
            )}
          </div>

          <SearchableSelect
            label={t('bookForm.publisher')}
            value={formData.publisher_id}
            onChange={(v) => updateField('publisher_id', v)}
            options={publishers}
            placeholder="Search and select publisher..."
            dark
            onAddNew={handleAddNewPublisher}
            addNewLabel="+ New Publisher"
          />

          <AppleInput
            label={t('bookForm.publishDate')}
            value={formData.publish_date}
            onChange={(v) => updateField('publish_date', v)}
            type="date"
            dark
          />

          <SearchableSelect
            label={t('bookForm.category')}
            value={formData.category_id}
            onChange={(v) => updateField('category_id', v)}
            options={categories}
            placeholder="Search and select category..."
            dark
            error={errors.category_id}
            onAddNew={() => {
              setCategoryFormData({ name: '', intro: '' });
              setShowCategoryModal(true);
            }}
            addNewLabel="+ New Category"
          />

          <SearchableSelect
            label={t('bookForm.bookshelf')}
            value={formData.bookshelf_id}
            onChange={(v) => updateField('bookshelf_id', v)}
            options={bookshelves}
            placeholder="Search and select location..."
            dark
            onAddNew={handleAddNewBookshelf}
            addNewLabel="+ New Bookshelf"
          />
        </div>
      </Container>
    </Section>
  );

  const detailsSection = (
    <Section dark style={{ padding: '80px 24px' }}>
      <Container>
        <h2 className="book-form-section-title">
          Physical Details
        </h2>

        <div style={{ 
          display: 'grid', 
          gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', 
          gap: '0 32px',
          maxWidth: '800px',
          margin: '0 auto',
        }}>
          <SearchableSelect
            label={t('bookForm.binding')}
            value={formData.binding_type}
            onChange={(v) => updateField('binding_type', v)}
            options={bookOptions.binding_types.map(name => ({ id: name, name }))}
            placeholder="精装 / 平装..."
            dark
          />

          <SearchableSelect
            label={t('bookForm.paper')}
            value={formData.paper_type}
            onChange={(v) => updateField('paper_type', v)}
            options={bookOptions.paper_types.map(name => ({ id: name, name }))}
            placeholder="铜版纸 / 胶版纸..."
            dark
          />

          <AppleInput
            label={t('bookForm.pages')}
            value={formData.pages ?? ''}
            onChange={(v) => updateField('pages', v ? Number(v) : null)}
            type="number"
            placeholder="0"
            dark
          />

          <AppleInput
            label={t('bookForm.bookCount')}
            value={formData.book_count ?? ''}
            onChange={(v) => updateField('book_count', v ? Number(v) : null)}
            type="number"
            placeholder="1"
            dark
          />

          <SearchableSelect
            label={t('bookForm.language')}
            value={formData.language}
            onChange={(v) => updateField('language', v)}
            options={bookOptions.languages.map(name => ({ id: name, name }))}
            placeholder="中文 / 英文..."
            dark
          />

          <SearchableSelect
            label={t('bookForm.compose')}
            value={formData.compose_type}
            onChange={(v) => updateField('compose_type', v)}
            options={bookOptions.compose_types.map(name => ({ id: name, name }))}
            placeholder="横排 / 竖排"
            dark
          />

          <SearchableSelect
            label={t('bookForm.brand')}
            value={formData.brand_id}
            onChange={(v) => updateField('brand_id', v)}
            options={brands}
            placeholder="Search and select brand..."
            dark
            onAddNew={handleAddNewBrand}
            addNewLabel="+ New Brand"
          />

          <SearchableSelect
            label="Book Series"
            value={formData.book_series_id}
            onChange={(v) => updateField('book_series_id', v)}
            options={series}
            placeholder="Search and select series..."
            dark
            onAddNew={handleAddNewSeries}
            addNewLabel="+ New Series"
          />
        </div>
      </Container>
    </Section>
  );

  const pricingSection = (
    <Section dark style={{ padding: '80px 24px' }}>
      <Container>
        <h2 className="book-form-section-title">
          Purchase & Pricing
        </h2>

        <div style={{ 
          display: 'grid', 
          gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', 
          gap: '0 32px',
          maxWidth: '800px',
          margin: '0 auto',
        }}>
          <AppleInput
            label="Price (CNY)"
            value={formData.price ?? ''}
            onChange={(v) => updateField('price', v ? Number(v) : null)}
            type="number"
            step="0.01"
            placeholder="0.00"
            dark
          />

          <AppleInput
            label="Purchase Price (CNY)"
            value={formData.purchase_price ?? ''}
            onChange={(v) => updateField('purchase_price', v ? Number(v) : null)}
            type="number"
            step="0.01"
            placeholder="0.00"
            dark
          />

          <AppleInput
            label={t('bookForm.purchaseDate')}
            value={formData.purchase_date}
            onChange={(v) => updateField('purchase_date', v)}
            type="date"
            dark
          />

          <SearchableSelect
            label={t('bookForm.purchaseStore')}
            value={formData.purchase_store}
            onChange={(v) => updateField('purchase_store', v)}
            options={purchaseStores.map(name => ({ id: name, name }))}
            placeholder="京东自营 / 当当..."
            dark
          />

          <AppleInput
            label={t('bookForm.doubanScore')}
            value={formData.douban_score ?? ''}
            onChange={(v) => updateField('douban_score', v ? Number(v) : null)}
            step="0.1"
            min="0"
            max="10"
            placeholder="0 - 10"
            dark
          />

          <AppleInput
            label={t('bookForm.edition')}
            value={formData.edition}
            onChange={(v) => updateField('edition', v)}
            placeholder="1st Edition"
            dark
          />

          <AppleInput
            label={t('bookForm.printing')}
            value={formData.printing_info}
            onChange={(v) => updateField('printing_info', v)}
            placeholder="1st Printing"
            dark
          />

          <AppleInput
            label={t('bookForm.printedNumber')}
            value={formData.printed_number ?? ''}
            onChange={(v) => updateField('printed_number', v ? Number(v) : null)}
            type="number"
            placeholder="0"
            dark
          />
        </div>
      </Container>
    </Section>
  );

  const contentSection = (
    <Section dark style={{ padding: '80px 24px' }}>
      <Container>
        <h2 className="book-form-section-title">
          Content & Metadata
        </h2>

        <div style={{ maxWidth: '800px', margin: '0 auto' }}>
          <AppleInput
            label={t('bookForm.thumbImage')}
            value={formData.thumb_image}
            onChange={(v) => updateField('thumb_image', v)}
            placeholder="https://..."
            dark
          />
          <label className="book-form-check-label" style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 8, marginBottom: 16 }}>
            <input type="checkbox" className="book-form-checkbox" checked={formData.thumb_image === `images/books/${formData.isbn}.webp`}
              onChange={(e) => {
                if (e.target.checked) {
                  updateField('thumb_image', `images/books/${formData.isbn}.webp`);
                } else {
                  updateField('thumb_image', apiThumbUrl || '');
                }
              }}
            />
            Use Default (images/books/{formData.isbn || 'ISBN'}.webp)
          </label>

          <AppleInput
            label="External Link"
            value={formData.link}
            onChange={(v) => updateField('link', v)}
            placeholder="https://douban.com/..."
            dark
          />

          <AppleInput
            label={t('bookForm.catalog')}
            value={formData.catalog}
            onChange={(v) => updateField('catalog', v)}
            placeholder="Table of contents..."
            multiline
            rows={6}
            dark
          />

          <AppleInput
            label={t('bookForm.introduction')}
            value={formData.introduction}
            onChange={(v) => updateField('introduction', v)}
            placeholder="Book introduction..."
            multiline
            rows={6}
            dark
          />

          <AppleInput
            label={t('bookForm.summary')}
            value={formData.summary}
            onChange={(v) => updateField('summary', v)}
            placeholder="Brief summary..."
            multiline
            rows={4}
            dark
          />

          <div style={{ marginBottom: '24px' }}>
            <label className="book-form-label book-form-label--dark" style={{ marginBottom: '12px' }}>
              Tags
            </label>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
              {formData.tags.map(tag => (
                <span key={tag} className="book-form-chip book-form-chip--tag">
                  {tag}
                  <button
                    type="button"
                    onClick={() => handleTagRemove(tag)}
                    className="book-form-chip-remove"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>
            <input
              type="text"
              placeholder="Add tag and press Enter"
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  handleTagAdd(e.currentTarget.value);
                  e.currentTarget.value = '';
                }
              }}
              className="book-form-input book-form-input--dark"
            />
          </div>

          <div style={{ 
            display: 'flex', 
            alignItems: 'center', 
            gap: '12px',
            marginBottom: '24px',
          }}>
            <input
              type="checkbox"
              id="registered"
              className="book-form-checkbox"
              checked={formData.registered}
              onChange={(e) => updateField('registered', e.target.checked)}
            />
            <label htmlFor="registered" className="book-form-check-label">
              Registered in library system
            </label>
          </div>

          {!isWishlist && (
          <div style={{ 
            display: 'flex', 
            alignItems: 'center', 
            gap: '12px',
            marginBottom: '24px',
          }}>
            <input
              type="checkbox"
              id="in_wish"
              className="book-form-checkbox"
              checked={formData.in_wish}
              onChange={(e) => updateField('in_wish', e.target.checked)}
            />
            <label htmlFor="in_wish" className="book-form-check-label">
              {t('bookForm.wishlist')}
            </label>
          </div>
          )}

          <div style={{ marginBottom: '24px' }}>
            <label className="book-form-label book-form-label--dark" style={{ marginBottom: '12px' }}>
              Read State
            </label>
            <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
              {['unread', 'reading', 'read', 'abandoned'].map(state => (
                <button
                  key={state}
                  type="button"
                  onClick={() => updateField('read_state', state)}
                  className={`book-form-state-btn${formData.read_state === state ? ' is-active' : ''}`}
                >
                  {state}
                </button>
              ))}
            </div>
          </div>
        </div>
      </Container>
    </Section>
  );

  const submitSection = (
    <Section dark style={{ padding: '60px 24px', minHeight: 'auto' }}>
      <Container style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: '24px' }}>
        {submitSuccess && (
          <div className="book-form-success">
            ✓ Book {mode === 'create' ? 'created' : 'updated'} successfully!
          </div>
        )}
        
        <div style={{ display: 'flex', gap: '16px', flexWrap: 'wrap', justifyContent: 'center' }}>
          <AppleButton 
            variant="primary" 
            type="submit" 
            disabled={isSubmitting}
            style={{ minWidth: '200px' }}
          >
            {isSubmitting ? 'Processing...' : mode === 'create' ? 'Create Book' : 'Update Book'}
          </AppleButton>
          
          <AppleButton 
            variant="pill-outline" 
            type="button"
            onClick={() => window.location.reload()}
          >
            Reset Form
          </AppleButton>
        </div>

        <p className="book-form-required-note">
          All fields marked with <span className="book-form-required">*</span> are required
        </p>
      </Container>
    </Section>
  );

  if (loadingBook) return <div className="book-form-loading">Loading book data...</div>;

  return (
    <div className="section light book-form-page" style={{
      fontFamily: TYPOGRAPHY.fontText,
      minHeight: '100vh',
      margin: 0,
      padding: 0,
    }}>
      
      <form onSubmit={handleSubmit} noValidate>
        {heroSection}
        {basicInfoSection}
        {detailsSection}
        {pricingSection}
        {contentSection}
        {submitSection}
      </form>

      {showPublisherModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowPublisherModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Publisher</h3>

            <AppleInput
              label="Publisher Name"
              value={publisherFormData.name}
              onChange={(v) => setPublisherFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter publisher name"
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label={t('bookForm.introduction')}
              value={publisherFormData.intro}
              onChange={(v) => setPublisherFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label="Logo URL"
              value={publisherFormData.logo}
              onChange={(v) => setPublisherFormData(prev => ({ ...prev, logo: v }))}
              placeholder="https://example.com/logo.png"
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowPublisherModal(false)}
                disabled={publisherSaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSavePublisher}
                disabled={publisherSaving || !publisherFormData.name.trim()}
              >
                {publisherSaving ? 'Saving...' : 'Create Publisher'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}

      {showBookshelfModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowBookshelfModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Bookshelf</h3>

            <AppleInput
              label="Bookshelf Name"
              value={bookshelfFormData.name}
              onChange={(v) => setBookshelfFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter bookshelf name"
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label={t('bookForm.introduction')}
              value={bookshelfFormData.intro}
              onChange={(v) => setBookshelfFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowBookshelfModal(false)}
                disabled={bookshelfSaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSaveBookshelf}
                disabled={bookshelfSaving || !bookshelfFormData.name.trim()}
              >
                {bookshelfSaving ? 'Saving...' : 'Create Bookshelf'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}

      {showCategoryModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowCategoryModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Category</h3>

            <AppleInput
              label="Category Name"
              value={categoryFormData.name}
              onChange={(v) => setCategoryFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter category name"
              style={{ marginBottom: '16px' }}
            />

            <SearchableSelect
              label="Parent Category"
              value={categoryFormData.parent ? parseInt(categoryFormData.parent) : null}
              onChange={(v) => setCategoryFormData(prev => ({ ...prev, parent: v || '' }))}
              options={categories.map(c => ({ id: c.id, name: c.name }))}
              placeholder="None (root category)"
            />

            <AppleInput
              label={t('bookForm.introduction')}
              value={categoryFormData.intro}
              onChange={(v) => setCategoryFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowCategoryModal(false)}
                disabled={categorySaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSaveCategory}
                disabled={categorySaving || !categoryFormData.name.trim()}
              >
                {categorySaving ? 'Saving...' : 'Create Category'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}

      {showBrandModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowBrandModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Brand</h3>

            <AppleInput
              label="Brand Name"
              value={brandFormData.name}
              onChange={(v) => setBrandFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter brand name"
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label={t('bookForm.introduction')}
              value={brandFormData.intro}
              onChange={(v) => setBrandFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowBrandModal(false)}
                disabled={brandSaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSaveBrand}
                disabled={brandSaving || !brandFormData.name.trim()}
              >
                {brandSaving ? 'Saving...' : 'Create Brand'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}

      {showAuthorModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowAuthorModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Author</h3>

            <AppleInput
              label="Author Name (Required)"
              value={authorFormData.name}
              onChange={(v) => setAuthorFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter author name"
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label="Chinese Name"
              value={authorFormData.name_cn}
              onChange={(v) => setAuthorFormData(prev => ({ ...prev, name_cn: v }))}
              placeholder="中文名"
              style={{ marginBottom: '16px' }}
            />

            <div className="book-form-field" style={{ marginBottom: '16px' }}>
              <label className="book-form-label">Nation</label>
              <select
                value={authorFormData.nation}
                onChange={(e) => setAuthorFormData(prev => ({ ...prev, nation: e.target.value }))}
                className="book-form-input book-form-select"
              >
                {nations.map(n => (
                  <option key={n} value={n}>{n}</option>
                ))}
              </select>
            </div>

            <div className="book-form-field" style={{ marginBottom: '16px' }}>
              <label className="book-form-label">Dynasty</label>
              <select
                value={authorFormData.dynasty}
                onChange={(e) => setAuthorFormData(prev => ({ ...prev, dynasty: e.target.value }))}
                className="book-form-input book-form-select"
              >
                <option value="">None</option>
                {dynasties.map(d => (
                  <option key={d} value={d}>{d}</option>
                ))}
              </select>
            </div>

            <AppleInput label={t('bookForm.introduction')}
              value={authorFormData.intro}
              onChange={(v) => setAuthorFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label="Photo URL"
              value={authorFormData.photo}
              onChange={(v) => setAuthorFormData(prev => ({ ...prev, photo: v }))}
              placeholder="https://example.com/photo.jpg"
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowAuthorModal(false)}
                disabled={authorSaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSaveAuthor}
                disabled={authorSaving || !authorFormData.name.trim()}
              >
                {authorSaving ? 'Saving...' : 'Create Author'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}

      {showSeriesModal && createPortal(
        <div className="glass-modal-overlay" onClick={() => setShowSeriesModal(false)}>
          <div className="glass-modal" onClick={e => e.stopPropagation()}>
            <h3 className="glass-modal-title">New Series</h3>

            <AppleInput
              label="Series Name"
              value={seriesFormData.name}
              onChange={(v) => setSeriesFormData(prev => ({ ...prev, name: v }))}
              required
              placeholder="Enter series name"
              style={{ marginBottom: '16px' }}
            />

            <AppleInput
              label={t('bookForm.introduction')}
              value={seriesFormData.intro}
              onChange={(v) => setSeriesFormData(prev => ({ ...prev, intro: v }))}
              placeholder="Brief introduction"
              multiline
              rows={3}
              style={{ marginBottom: '24px' }}
            />

            <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
              <AppleButton
                variant="pill-outline"
                onClick={() => setShowSeriesModal(false)}
                disabled={seriesSaving}
              >
                Cancel
              </AppleButton>
              <AppleButton
                variant="pill"
                onClick={handleSaveSeries}
                disabled={seriesSaving || !seriesFormData.name.trim()}
              >
                {seriesSaving ? 'Saving...' : 'Create Series'}
              </AppleButton>
            </div>
          </div>
        </div>,
        document.body
      )}


      <footer className="book-form-footer">
        <Container>
          <p>Personal Library Management System</p>
          <p>Designed with Apple Design System principles</p>
        </Container>
      </footer>
    </div>
  );
}

export default BookFormPage;
