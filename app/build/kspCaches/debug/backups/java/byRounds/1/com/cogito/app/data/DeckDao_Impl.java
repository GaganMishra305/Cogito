package com.cogito.app.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.cogito.app.model.Deck;
import com.cogito.app.model.SourceType;
import java.lang.Class;
import java.lang.Exception;
import java.lang.IllegalArgumentException;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class DeckDao_Impl implements DeckDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Deck> __insertionAdapterOfDeck;

  private final EntityDeletionOrUpdateAdapter<Deck> __deletionAdapterOfDeck;

  private final EntityDeletionOrUpdateAdapter<Deck> __updateAdapterOfDeck;

  private final SharedSQLiteStatement __preparedStmtOfDeleteDeckById;

  private final SharedSQLiteStatement __preparedStmtOfUpdateDeckProgress;

  private final SharedSQLiteStatement __preparedStmtOfUpdateDeckCardCount;

  public DeckDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfDeck = new EntityInsertionAdapter<Deck>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `decks` (`id`,`title`,`createdAt`,`cardCount`,`sourceType`,`gutenbergBookId`,`totalChapters`,`chaptersCovered`,`coveragePercent`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Deck entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindLong(3, entity.getCreatedAt());
        statement.bindLong(4, entity.getCardCount());
        statement.bindString(5, __SourceType_enumToString(entity.getSourceType()));
        if (entity.getGutenbergBookId() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getGutenbergBookId());
        }
        if (entity.getTotalChapters() == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, entity.getTotalChapters());
        }
        statement.bindLong(8, entity.getChaptersCovered());
        statement.bindDouble(9, entity.getCoveragePercent());
      }
    };
    this.__deletionAdapterOfDeck = new EntityDeletionOrUpdateAdapter<Deck>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `decks` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Deck entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfDeck = new EntityDeletionOrUpdateAdapter<Deck>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `decks` SET `id` = ?,`title` = ?,`createdAt` = ?,`cardCount` = ?,`sourceType` = ?,`gutenbergBookId` = ?,`totalChapters` = ?,`chaptersCovered` = ?,`coveragePercent` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Deck entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindLong(3, entity.getCreatedAt());
        statement.bindLong(4, entity.getCardCount());
        statement.bindString(5, __SourceType_enumToString(entity.getSourceType()));
        if (entity.getGutenbergBookId() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getGutenbergBookId());
        }
        if (entity.getTotalChapters() == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, entity.getTotalChapters());
        }
        statement.bindLong(8, entity.getChaptersCovered());
        statement.bindDouble(9, entity.getCoveragePercent());
        statement.bindLong(10, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteDeckById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM decks WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateDeckProgress = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE decks SET chaptersCovered = ?, coveragePercent = ?, cardCount = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateDeckCardCount = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE decks SET cardCount = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertDeck(final Deck deck, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfDeck.insertAndReturnId(deck);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteDeck(final Deck deck, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfDeck.handle(deck);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateDeck(final Deck deck, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfDeck.handle(deck);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteDeckById(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteDeckById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteDeckById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateDeckProgress(final long id, final int chaptersCovered,
      final float coveragePercent, final int cardCount,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateDeckProgress.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, chaptersCovered);
        _argIndex = 2;
        _stmt.bindDouble(_argIndex, coveragePercent);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, cardCount);
        _argIndex = 4;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateDeckProgress.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateDeckCardCount(final long id, final int cardCount,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateDeckCardCount.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, cardCount);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateDeckCardCount.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Deck>> getAllDecks() {
    final String _sql = "SELECT * FROM decks ORDER BY createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"decks"}, new Callable<List<Deck>>() {
      @Override
      @NonNull
      public List<Deck> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfCardCount = CursorUtil.getColumnIndexOrThrow(_cursor, "cardCount");
          final int _cursorIndexOfSourceType = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceType");
          final int _cursorIndexOfGutenbergBookId = CursorUtil.getColumnIndexOrThrow(_cursor, "gutenbergBookId");
          final int _cursorIndexOfTotalChapters = CursorUtil.getColumnIndexOrThrow(_cursor, "totalChapters");
          final int _cursorIndexOfChaptersCovered = CursorUtil.getColumnIndexOrThrow(_cursor, "chaptersCovered");
          final int _cursorIndexOfCoveragePercent = CursorUtil.getColumnIndexOrThrow(_cursor, "coveragePercent");
          final List<Deck> _result = new ArrayList<Deck>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Deck _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final int _tmpCardCount;
            _tmpCardCount = _cursor.getInt(_cursorIndexOfCardCount);
            final SourceType _tmpSourceType;
            _tmpSourceType = __SourceType_stringToEnum(_cursor.getString(_cursorIndexOfSourceType));
            final Integer _tmpGutenbergBookId;
            if (_cursor.isNull(_cursorIndexOfGutenbergBookId)) {
              _tmpGutenbergBookId = null;
            } else {
              _tmpGutenbergBookId = _cursor.getInt(_cursorIndexOfGutenbergBookId);
            }
            final Integer _tmpTotalChapters;
            if (_cursor.isNull(_cursorIndexOfTotalChapters)) {
              _tmpTotalChapters = null;
            } else {
              _tmpTotalChapters = _cursor.getInt(_cursorIndexOfTotalChapters);
            }
            final int _tmpChaptersCovered;
            _tmpChaptersCovered = _cursor.getInt(_cursorIndexOfChaptersCovered);
            final float _tmpCoveragePercent;
            _tmpCoveragePercent = _cursor.getFloat(_cursorIndexOfCoveragePercent);
            _item = new Deck(_tmpId,_tmpTitle,_tmpCreatedAt,_tmpCardCount,_tmpSourceType,_tmpGutenbergBookId,_tmpTotalChapters,_tmpChaptersCovered,_tmpCoveragePercent);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getDeckById(final long id, final Continuation<? super Deck> $completion) {
    final String _sql = "SELECT * FROM decks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Deck>() {
      @Override
      @Nullable
      public Deck call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfCardCount = CursorUtil.getColumnIndexOrThrow(_cursor, "cardCount");
          final int _cursorIndexOfSourceType = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceType");
          final int _cursorIndexOfGutenbergBookId = CursorUtil.getColumnIndexOrThrow(_cursor, "gutenbergBookId");
          final int _cursorIndexOfTotalChapters = CursorUtil.getColumnIndexOrThrow(_cursor, "totalChapters");
          final int _cursorIndexOfChaptersCovered = CursorUtil.getColumnIndexOrThrow(_cursor, "chaptersCovered");
          final int _cursorIndexOfCoveragePercent = CursorUtil.getColumnIndexOrThrow(_cursor, "coveragePercent");
          final Deck _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final int _tmpCardCount;
            _tmpCardCount = _cursor.getInt(_cursorIndexOfCardCount);
            final SourceType _tmpSourceType;
            _tmpSourceType = __SourceType_stringToEnum(_cursor.getString(_cursorIndexOfSourceType));
            final Integer _tmpGutenbergBookId;
            if (_cursor.isNull(_cursorIndexOfGutenbergBookId)) {
              _tmpGutenbergBookId = null;
            } else {
              _tmpGutenbergBookId = _cursor.getInt(_cursorIndexOfGutenbergBookId);
            }
            final Integer _tmpTotalChapters;
            if (_cursor.isNull(_cursorIndexOfTotalChapters)) {
              _tmpTotalChapters = null;
            } else {
              _tmpTotalChapters = _cursor.getInt(_cursorIndexOfTotalChapters);
            }
            final int _tmpChaptersCovered;
            _tmpChaptersCovered = _cursor.getInt(_cursorIndexOfChaptersCovered);
            final float _tmpCoveragePercent;
            _tmpCoveragePercent = _cursor.getFloat(_cursorIndexOfCoveragePercent);
            _result = new Deck(_tmpId,_tmpTitle,_tmpCreatedAt,_tmpCardCount,_tmpSourceType,_tmpGutenbergBookId,_tmpTotalChapters,_tmpChaptersCovered,_tmpCoveragePercent);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<Deck> getDeckByIdFlow(final long id) {
    final String _sql = "SELECT * FROM decks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"decks"}, new Callable<Deck>() {
      @Override
      @Nullable
      public Deck call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfCardCount = CursorUtil.getColumnIndexOrThrow(_cursor, "cardCount");
          final int _cursorIndexOfSourceType = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceType");
          final int _cursorIndexOfGutenbergBookId = CursorUtil.getColumnIndexOrThrow(_cursor, "gutenbergBookId");
          final int _cursorIndexOfTotalChapters = CursorUtil.getColumnIndexOrThrow(_cursor, "totalChapters");
          final int _cursorIndexOfChaptersCovered = CursorUtil.getColumnIndexOrThrow(_cursor, "chaptersCovered");
          final int _cursorIndexOfCoveragePercent = CursorUtil.getColumnIndexOrThrow(_cursor, "coveragePercent");
          final Deck _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final int _tmpCardCount;
            _tmpCardCount = _cursor.getInt(_cursorIndexOfCardCount);
            final SourceType _tmpSourceType;
            _tmpSourceType = __SourceType_stringToEnum(_cursor.getString(_cursorIndexOfSourceType));
            final Integer _tmpGutenbergBookId;
            if (_cursor.isNull(_cursorIndexOfGutenbergBookId)) {
              _tmpGutenbergBookId = null;
            } else {
              _tmpGutenbergBookId = _cursor.getInt(_cursorIndexOfGutenbergBookId);
            }
            final Integer _tmpTotalChapters;
            if (_cursor.isNull(_cursorIndexOfTotalChapters)) {
              _tmpTotalChapters = null;
            } else {
              _tmpTotalChapters = _cursor.getInt(_cursorIndexOfTotalChapters);
            }
            final int _tmpChaptersCovered;
            _tmpChaptersCovered = _cursor.getInt(_cursorIndexOfChaptersCovered);
            final float _tmpCoveragePercent;
            _tmpCoveragePercent = _cursor.getFloat(_cursorIndexOfCoveragePercent);
            _result = new Deck(_tmpId,_tmpTitle,_tmpCreatedAt,_tmpCardCount,_tmpSourceType,_tmpGutenbergBookId,_tmpTotalChapters,_tmpChaptersCovered,_tmpCoveragePercent);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private String __SourceType_enumToString(@NonNull final SourceType _value) {
    switch (_value) {
      case TOPIC: return "TOPIC";
      case GUTENBERG_BOOK: return "GUTENBERG_BOOK";
      case UPLOADED_TEXT: return "UPLOADED_TEXT";
      default: throw new IllegalArgumentException("Can't convert enum to string, unknown enum value: " + _value);
    }
  }

  private SourceType __SourceType_stringToEnum(@NonNull final String _value) {
    switch (_value) {
      case "TOPIC": return SourceType.TOPIC;
      case "GUTENBERG_BOOK": return SourceType.GUTENBERG_BOOK;
      case "UPLOADED_TEXT": return SourceType.UPLOADED_TEXT;
      default: throw new IllegalArgumentException("Can't convert value to enum, unknown value: " + _value);
    }
  }
}
