package jwium.lab6.messageboard.web.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.List;
import jwium.lab6.messageboard.web.entities.AuthorEntity;
import jwium.lab6.messageboard.web.entities.MessageEntity;

/**
 * JPA helper for reading, persisting, and deleting authors and messages
 * using resource-local EntityManager transactions.
 *
 * @author Rafal Lobaza
 * @version 1.3
 */
public class JpaBoardDao {

    private static final String PU_NAME = "messageboard_local_pu";
    private static EntityManagerFactory emf;

    private static synchronized EntityManagerFactory getEmf() {
        if (emf == null) {
            emf = Persistence.createEntityManagerFactory(PU_NAME);
        }
        return emf;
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
        EntityManager em = getEmf().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            AuthorEntity author = findOrCreateAuthor(em, authorName);
            MessageEntity message = new MessageEntity(content, author);
            em.persist(message);

            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                try {
                    tx.rollback();
                } catch (RuntimeException ignored) {
                }
            }
            throw new IllegalStateException("Failed to persist message", e);
        } finally {
            em.close();
        }
    }

    public void deleteMessage(long id) {
        EntityManager em = getEmf().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            MessageEntity message = em.find(MessageEntity.class, id);
            if (message != null) {
                em.remove(message);
            }

            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                try {
                    tx.rollback();
                } catch (RuntimeException ignored) {
                }
            }
            throw new IllegalStateException("Failed to delete message " + id, e);
        } finally {
            em.close();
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