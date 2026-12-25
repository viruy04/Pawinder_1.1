const http = require("node:http");
const {DatabaseSync} = require("node:sqlite");
const db=new DatabaseSync("pets.sqlite");
db.exec("CREATE TABLE pets(id INTEGER PRIMARY KEY, name TEXT NOT NULL, payload TEXT NOT NULL)");
const insert=db.prepare("INSERT INTO pets VALUES(?,?,?)");
for(let id=1;id<=60;id++) insert.run(id,"Pet-"+id,JSON.stringify({id,name:"Pet-"+id,breed:"Fixture",description:"Synthetic pet for TC-40",photoUrl:null}));
const count=db.prepare("SELECT count(*) AS n FROM pets").get().n;
const page=db.prepare("SELECT payload FROM pets ORDER BY id LIMIT ? OFFSET ?");
http.createServer((req,res)=>{
 const url=new URL(req.url,"http://127.0.0.1:18066");
 if(req.method!=="GET"||!["/health","/api/pets"].includes(url.pathname)){res.writeHead(404);res.end();return}
 let body;
 if(url.pathname==="/health") body={count};
 else {const size=Number(url.searchParams.get("size")),n=Number(url.searchParams.get("page"));if(!Number.isInteger(size)||size!==1||!Number.isInteger(n)||n<0||n>=count){res.writeHead(400);res.end();return}body=page.all(size,n*size).map(r=>JSON.parse(r.payload))}
 res.writeHead(200,{"Content-Type":"application/json"});res.end(JSON.stringify(body));
 console.log(new Date().toISOString(),req.method,url.pathname+url.search,200);
}).listen(18066,"127.0.0.1",()=>console.log("READY 127.0.0.1:18066; SQLite pets="+count));
