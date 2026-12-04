FROM nginx:1.27-alpine

# Copy standalone WebAR frontend
COPY . /usr/share/nginx/html

# Remove documentation/Docker metadata from served root
RUN rm -f /usr/share/nginx/html/Dockerfile /usr/share/nginx/html/README.md

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
