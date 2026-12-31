// src/MyLibrary.js
import React, { useCallback, useState } from 'react';
import { Routes, Route } from 'react-router-dom';
import { AuthProvider } from './AuthContext';
import { BackgroundProvider } from './BackgroundContext';
import './i18n';
import Header from './components/Header';
import Books from './components/Books';
import Authors from './components/Authors';
import Publishers from './components/Publishers';
import Categories from './components/Categories';
import Bookshelves from './components/Bookshelves';
import BookCollections from './components/BookCollections';
import ReadingPlans from './components/ReadingPlans';
import Brands from './components/Brands';
import Wishlist from './components/Wishlist';
import Archived from './components/Archived';
import Series from './components/Series';
import BookDetails from './components/BookDetails';
import BookFormPage from './components/BookFormPage';
import AuthorDetails from './components/AuthorDetails';
import PublisherDetails from './components/PublisherDetails';
import CategoryDetails from './components/CategoryDetails';
import BrandDetails from './components/BrandDetails';
import BookshelfDetails from './components/BookshelfDetails';
import BookCollectionDetails from './components/BookCollectionDetails';
import ReadingPlanDetails from './components/ReadingPlanDetails';
import SeriesDetails from './components/SeriesDetails';
import Login from './components/Login';
import Register from './components/Register';
import StatsPage from './components/StatsPage';
import ExportPage from './components/ExportPage';
import Settings from './components/Settings';
import AdminPage from './components/AdminPage';
import Assistant from './components/Assistant';
import LibraryHome from './components/LibraryHome';
import AuthSheet from './components/AuthSheet';
import './MyLibrary.css';

function MyLibrary() {
  const [authOpen, setAuthOpen] = useState(false);
  const openAuth = useCallback(() => setAuthOpen(true), []);
  const closeAuth = useCallback(() => setAuthOpen(false), []);
  const [assistantActive, setAssistantActive] = useState(false);
  const [assistantSummonToken, setAssistantSummonToken] = useState(0);
  const summonAssistant = useCallback(() => {
    setAssistantActive(true);
    setAssistantSummonToken((value) => value + 1);
  }, []);
  const restAssistant = useCallback(() => setAssistantActive(false), []);

  return (
    <AuthProvider>
      <BackgroundProvider>
        <div className="MyLibrary">
          <Header
            isMyLibrary={true}
            onOpenAuth={openAuth}
            assistantActive={assistantActive}
            onSummonAssistant={summonAssistant}
          />
          <main className="mylibrary-main">
            <Routes>
              <Route path="/" element={<LibraryHome onOpenAuth={openAuth} />} />
              <Route path="login" element={<Login />} />
              <Route path="wishlist" element={<Wishlist />} />
              <Route path="register" element={<Register />} />
              <Route path="books" element={<Books />} />
              <Route path="books/edit/:bookId" element={<BookFormPage />} />
              <Route path="books/create" element={<BookFormPage />} />
              <Route path="books/:id" element={<BookDetails />} />

              <Route path="authors" element={<Authors />} />
              <Route path="authors/:id" element={<AuthorDetails />} />

              <Route path="publishers" element={<Publishers />} />
              <Route path="publishers/:id" element={<PublisherDetails />} />

              <Route path="categories" element={<Categories />} />
              <Route path="categories/:id" element={<CategoryDetails />} />

              <Route path="bookshelves" element={<Bookshelves />} />
              <Route path="bookshelves/:id" element={<BookshelfDetails />} />


              <Route path="book-collections" element={<BookCollections />} />
              <Route path="book-collections/:id" element={<BookCollectionDetails />} />
              <Route path="reading-plans" element={<ReadingPlans />} />
              <Route path="reading-plans/:id" element={<ReadingPlanDetails />} />
              <Route path="brands" element={<Brands />} />
              <Route path="brands/:id" element={<BrandDetails />} />

              <Route path="series" element={<Series />} />
              <Route path="series/:id" element={<SeriesDetails />} />
              <Route path="stats" element={<StatsPage />} />
              <Route path="archived" element={<Archived />} />
              <Route path="export" element={<ExportPage />} />
              <Route path="settings" element={<Settings />} />
              <Route path="admin" element={<AdminPage />} />
            </Routes>
          </main>
          <Assistant
            active={assistantActive}
            summonToken={assistantSummonToken}
            onRest={restAssistant}
          />
          <AuthSheet open={authOpen} onClose={closeAuth} />
        </div>
      </BackgroundProvider>
    </AuthProvider>
  );
}

export default MyLibrary;
