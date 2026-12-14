package edu.bubt.findit;

interface AuthDao {
    User login(String email,char[] password)throws Exception;
    void register(String name,String email,char[] password)throws Exception;
}
final class JdbcAuthDao implements AuthDao {
    private record Credential(User user,String hash){}
    public User login(String email,char[] password)throws Exception{
        var rows=Db.read(c->Db.query(c,"SELECT * FROM users WHERE email=?",r->new Credential(new User(r.getLong("user_id"),r.getString("full_name"),r.getString("email"),r.getString("role")),r.getString("password_hash")),email.strip().toLowerCase(java.util.Locale.ROOT)));
        if(rows.isEmpty()||!Passwords.verify(password,rows.getFirst().hash()))throw new IllegalArgumentException("Incorrect email or password.");return rows.getFirst().user();
    }
    public void register(String name,String email,char[] password)throws Exception{create(name,email,password,"STUDENT");}
    static void create(String name,String email,char[] password,String role)throws Exception{
        name=name.strip();email=email.strip().toLowerCase(java.util.Locale.ROOT);
        Db.require(!name.isBlank()&&name.length()<=100,"Enter a name (1–100 characters).");Db.require(email.length()<=190&&email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"),"Enter a valid email address.");Db.require(password.length>=8&&password.length<=128,"Password must contain 8–128 characters.");
        String n=name,e=email,hash=Passwords.hash(password);
        try{Db.read(c->Db.update(c,"INSERT INTO users(full_name,email,password_hash,role) VALUES (?,?,?,?)",n,e,hash,role));}catch(java.sql.SQLIntegrityConstraintViolationException ex){throw new IllegalArgumentException("Email is already registered.");}
    }
}
