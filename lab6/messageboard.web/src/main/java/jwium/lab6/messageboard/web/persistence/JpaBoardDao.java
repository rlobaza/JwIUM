package jwium.lab6.messageboard.web.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.transaction.UserTransaction;
import java.util.List;
import javax.naming.InitialContext;
import jwium.lab6.messageboard.web.entities.AuthorEntity;
import jwium.lab6.messageboard.web.entities.MessageEntity;

/**
 * JPA helper for reading, persisting, and deleting authors and messages using JTA.
 *
 * @author Rafal Lobaza
 * @version 1.1
 */
public class JpaBoardDao {

    private static final String PU_NAME = "my_persistence_unit";
    private static EntityManagerFactory emf;

    private static synchronized EntityManagerFactory getEmf() {
        if (emf == null) {
            emf = Persistence.createEntityManagerFactory(PU_NAME);
        }
        return emf;
    }

    private UserTransaction getUserTransaction() {
        try {
            return (UserTransaction) new InitialContext().lookup("java:comp/UserTransaction");
        } catch (Exception e) {
            throw new IllegalStateException("Cannot lookup UserTransaction", e);
        }
    }

    private AuthorEntity findOrCreateAuthor(EntityManager em, String name) {
        String cleanName = (name == null || name.isBlank()) ? "unknown_user" : name.trim();
        List<AuthorEntity> found = em.createQuery(
                "SELECT a FROM AuthorEntity a WHERE a.name = :name", AuthorEntity.class)
                .setParameter("name", cleanName)
                .getResultList();

        if (!found.isEmpty()) {
            return found.get(0);
        }

        AuthorEntity author = new AuthorEntity(cleanName);
        em.persist(author);
        return author;
    }

    public void addMessage(String content, String authorName) {
        UserTransaction ut = getUserTransaction();
        boolean started = false;
        EntityManager em = null;
        try {
            ut.begin();
            started = true;
            em = getEmf().createEntityManager();
            em.joinTransaction();

            AuthorEntity author = findOrCreateAuthor(em, authorName);
            MessageEntity message = new MessageEntity(content, author);
            em.persist(message);

            ut.commit();
            started = false;
        } catch (Exception e) {
            if (started) {
                try {
                    ut.rollback();
                } catch (Exception ignored) {
                }
            }
            throw new IllegalStateException("Failed to persist message", e);
        } finally {
            if (em != null) {
                em.close();
            }
        }
    }

    public void deleteMessage(long id) {
        UserTransaction ut = getUserTransaction();
        boolean started = false;
        EntityManager em = null;
        try {
            ut.begin();
            started = true;
            em = getEmf().createEntityManager();
            em.joinTransaction();

            MessageEntity message = em.find(MessageEntity.class, id);
            if (message != null) {
                em.remove(message);
            }

            ut.commit();
            started = false;
        } catch (Exception e) {
            if (started) {
                try {
                    ut.rollback();
                } catch (Exception ignored) {
                }
            }
            throw new IllegalStateException("Failed to delete message " + id, e);
        } finally {
            if (em != null) {
                em.close();
            }
        }
    }

    public List<MessageEntity> getAllMessages() {
        EntityManager em = getEmf().createEntityManager();
        try {
            return em.createQuery(
                    "SELECT m FROM MessageEntity m JOIN FETCH m.author ORDER BY m.id DESC",
                    MessageEntity.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<AuthorEntity> getAllAuthors() {
        EntityManager em = getEmf().createEntityManager();
        try {
            return em.createQuery(
                    "SELECT a FROM AuthorEntity a ORDER BY a.name ASC",
                    AuthorEntity.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}