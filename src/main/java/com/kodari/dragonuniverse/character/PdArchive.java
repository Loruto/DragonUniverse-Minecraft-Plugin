package com.kodari.dragonuniverse.character;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** One immutable death record per generation. Latest record only can be voided. */
final class PdArchive {
    private final Path root;
    PdArchive(Path root)throws IOException{this.root=root;Files.createDirectories(root);}
    static String id(long now){return String.format(Locale.ROOT,"%019d-%s",Math.max(0,now),UUID.randomUUID());}
    static boolean valid(String id){return id!=null&&id.matches("[0-9]{19}-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    Path path(UUID owner,String id,boolean consumed){
        if(!valid(id))throw new IllegalArgumentException("Invalid PD record ID");
        return root.resolve(owner.toString()).resolve(id+(consumed?".voided.yml":".yml"));
    }
    record Record(String id,boolean consumed,Path path){}
    Optional<Record> latest(UUID owner)throws IOException{
        Path dir=root.resolve(owner.toString());if(!Files.isDirectory(dir))return Optional.empty();
        try(var stream=Files.list(dir)){
            return stream.filter(Files::isRegularFile).map(path->{
                String name=path.getFileName().toString();
                boolean used=name.endsWith(".voided.yml");
                if(!name.endsWith(".yml"))return null;
                String id=name.substring(0,name.length()-(used?11:4));
                return valid(id)?new Record(id,used,path):null;
            }).filter(Objects::nonNull).max(Comparator.comparing(Record::id).thenComparing(Record::consumed));
        }
    }
    void consume(UUID owner,String id)throws IOException{
        Path src=path(owner,id,false),dst=path(owner,id,true);
        if(Files.exists(dst)&&!Files.exists(src))return;
        if(Files.exists(dst))throw new IOException("Duplicate PD record");
        move(src,dst,false);
    }
    static void move(Path src,Path dst,boolean replace)throws IOException{
        try{if(replace)Files.move(src,dst,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);else Files.move(src,dst,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException ex){if(replace)Files.move(src,dst,StandardCopyOption.REPLACE_EXISTING);else Files.move(src,dst);}
    }
}
